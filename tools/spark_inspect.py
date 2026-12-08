#!/usr/bin/env python3
"""Fetch and inspect Minecraft Spark profiler reports directly from bytebin.

Zero external dependencies (Python 3 stdlib only). Downloads the raw gzipped
`SamplerData` protobuf from https://bytebin.lucko.me/<id> instead of scraping
the Spark web UI.

Examples:
    python3 tools/spark_inspect.py https://spark.lucko.me/GqT1f0K95J
    python3 tools/spark_inspect.py GqT1f0K95J --world --mods 25 --flat 30
    python3 tools/spark_inspect.py GqT1f0K95J --search fireEntityTickPre --search-depth 4
    python3 tools/spark_inspect.py GqT1f0K95J --tree-depth 8 --min-pct 1.0
"""

from __future__ import annotations

import argparse
import collections
import datetime
import gzip
import os
import re
import struct
import sys
import urllib.error
import urllib.request
from dataclasses import dataclass, field
from typing import Dict, Iterable, List, Optional, Sequence, Set, Tuple


BYTEBIN_BASE = "https://bytebin.lucko.me/"
USER_AGENT = "autisnautics-spark-inspect/1.0"


# ---------------------------------------------------------------------------
# Minimal protobuf wire-format decoder
# ---------------------------------------------------------------------------

def _read_varint(buf: memoryview, pos: int) -> Tuple[int, int]:
    result = 0
    shift = 0
    while True:
        b = buf[pos]
        pos += 1
        result |= (b & 0x7F) << shift
        if not (b & 0x80):
            return result, pos
        shift += 7


def _iter_fields(data: bytes | memoryview) -> Iterable[Tuple[int, int, object]]:
    """Yield (field_number, wire_type, value) for a protobuf message."""
    buf = memoryview(data)
    pos = 0
    end = len(buf)
    while pos < end:
        tag, pos = _read_varint(buf, pos)
        field_num = tag >> 3
        wire_type = tag & 0x07
        if wire_type == 0:  # varint
            val, pos = _read_varint(buf, pos)
            yield field_num, wire_type, val
        elif wire_type == 1:  # 64-bit
            val = bytes(buf[pos : pos + 8])
            pos += 8
            yield field_num, wire_type, val
        elif wire_type == 2:  # length-delimited
            length, pos = _read_varint(buf, pos)
            val = buf[pos : pos + length]
            pos += length
            yield field_num, wire_type, val
        elif wire_type == 5:  # 32-bit
            val = bytes(buf[pos : pos + 4])
            pos += 4
            yield field_num, wire_type, val
        else:
            raise ValueError(f"Unsupported protobuf wire type {wire_type} at offset {pos}")


def _to_signed32(v: int) -> int:
    v &= 0xFFFFFFFF
    return v - 0x100000000 if v >= 0x80000000 else v


def _decode_packed_doubles(buf: memoryview) -> List[float]:
    n = len(buf) // 8
    if n == 0:
        return []
    return list(struct.unpack(f"<{n}d", buf[: n * 8]))


def _decode_packed_varints(buf: memoryview) -> List[int]:
    out: List[int] = []
    pos = 0
    end = len(buf)
    while pos < end:
        v, pos = _read_varint(buf, pos)
        out.append(v)
    return out


def _decode_str_str_map_entry(buf: memoryview) -> Tuple[str, str]:
    k = ""
    v = ""
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 1 and wtype == 2:
            k = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 2 and wtype == 2:
            v = bytes(val).decode("utf-8", errors="replace")
    return k, v


def _decode_str_int_map_entry(buf: memoryview) -> Tuple[str, int]:
    k = ""
    v = 0
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 1 and wtype == 2:
            k = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 2 and wtype == 0:
            v = int(val)
    return k, v


# ---------------------------------------------------------------------------
# Spark protobuf data models (matched to spark-1.10.x SparkSamplerProtos)
# ---------------------------------------------------------------------------

@dataclass
class StackTraceNode:
    class_name: str = ""
    method_name: str = ""
    parent_line_number: int = 0
    line_number: int = 0
    method_desc: str = ""
    times: List[float] = field(default_factory=list)
    children_refs: List[int] = field(default_factory=list)
    total_time: float = 0.0
    self_time: float = 0.0


@dataclass
class ThreadNode:
    name: str = ""
    children: List[StackTraceNode] = field(default_factory=list)
    times: List[float] = field(default_factory=list)
    children_refs: List[int] = field(default_factory=list)
    total_time: float = 0.0


@dataclass
class RollingAverage:
    mean: float = 0.0
    max: float = 0.0
    min: float = 0.0
    median: float = 0.0
    p95: float = 0.0


@dataclass
class ChunkStats:
    x: int = 0
    z: int = 0
    total_entities: int = 0
    entity_counts: Dict[str, int] = field(default_factory=dict)


@dataclass
class WorldEntry:
    name: str = ""
    total_entities: int = 0
    chunks: List[ChunkStats] = field(default_factory=list)


@dataclass
class WorldStatistics:
    total_entities: int = 0
    entity_counts: Dict[str, int] = field(default_factory=dict)
    worlds: List[WorldEntry] = field(default_factory=list)


@dataclass
class SamplerMetadata:
    start_time: int = 0
    end_time: int = 0
    interval: int = 0
    number_of_ticks: int = 0
    sampler_engine: int = 0
    platform_name: str = ""
    platform_version: str = ""
    mc_version: str = ""
    spark_version: str = ""
    platform_brand: str = ""
    tps_1m: float = 0.0
    tps_5m: float = 0.0
    tps_15m: float = 0.0
    mspt_1m: Optional[RollingAverage] = None
    mspt_5m: Optional[RollingAverage] = None
    player_count: int = 0
    uptime_ms: int = 0
    world: Optional[WorldStatistics] = None


@dataclass
class SamplerData:
    metadata: SamplerMetadata = field(default_factory=SamplerMetadata)
    threads: List[ThreadNode] = field(default_factory=list)
    class_sources: Dict[str, str] = field(default_factory=dict)
    method_sources: Dict[str, str] = field(default_factory=dict)
    line_sources: Dict[str, str] = field(default_factory=dict)


# ---------------------------------------------------------------------------
# Protobuf decoders
# ---------------------------------------------------------------------------

def _decode_rolling_average(buf: memoryview) -> RollingAverage:
    ra = RollingAverage()
    for fnum, wtype, val in _iter_fields(buf):
        if wtype == 1:
            d = struct.unpack("<d", val)[0]
            if fnum == 1:
                ra.mean = d
            elif fnum == 2:
                ra.max = d
            elif fnum == 3:
                ra.min = d
            elif fnum == 4:
                ra.median = d
            elif fnum == 5:
                ra.p95 = d
    return ra


def _decode_chunk(buf: memoryview) -> ChunkStats:
    c = ChunkStats()
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 1 and wtype == 0:
            c.x = _to_signed32(int(val))
        elif fnum == 2 and wtype == 0:
            c.z = _to_signed32(int(val))
        elif fnum == 3 and wtype == 0:
            c.total_entities = int(val)
        elif fnum == 4 and wtype == 2:
            k, v = _decode_str_int_map_entry(val)
            c.entity_counts[k] = v
    return c


def _decode_world_entry(buf: memoryview) -> WorldEntry:
    w = WorldEntry()
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 1 and wtype == 2:
            w.name = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 2 and wtype == 0:
            w.total_entities = int(val)
        elif fnum == 3 and wtype == 2:  # Region
            for rfnum, rwtype, rval in _iter_fields(val):
                if rfnum == 2 and rwtype == 2:
                    w.chunks.append(_decode_chunk(rval))
    return w


def _decode_world_stats(buf: memoryview) -> WorldStatistics:
    ws = WorldStatistics()
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 1 and wtype == 0:
            ws.total_entities = int(val)
        elif fnum == 2 and wtype == 2:
            k, v = _decode_str_int_map_entry(val)
            ws.entity_counts[k] = v
        elif fnum == 3 and wtype == 2:
            ws.worlds.append(_decode_world_entry(val))
    return ws


def _decode_metadata(buf: memoryview) -> SamplerMetadata:
    md = SamplerMetadata()
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 2 and wtype == 0:
            md.start_time = int(val)
        elif fnum == 3 and wtype == 0:
            md.interval = int(val)
        elif fnum == 11 and wtype == 0:
            md.end_time = int(val)
        elif fnum == 12 and wtype == 0:
            md.number_of_ticks = int(val)
        elif fnum == 16 and wtype == 0:
            md.sampler_engine = int(val)
        elif fnum == 7 and wtype == 2:  # PlatformMetadata
            for pf, pw, pv in _iter_fields(val):
                if pw == 2:
                    s = bytes(pv).decode("utf-8", errors="replace")
                    if pf == 2:
                        md.platform_name = s
                    elif pf == 3:
                        md.platform_version = s
                    elif pf == 4:
                        md.mc_version = s
                    elif pf == 7:
                        md.spark_version = s
                    elif pf == 8:
                        md.platform_brand = s
        elif fnum == 8 and wtype == 2:  # PlatformStatistics
            for sf, sw, sv in _iter_fields(val):
                if sf == 3 and sw == 0:
                    md.uptime_ms = int(sv)
                elif sf == 4 and sw == 2:  # Tps
                    for tf, tw, tv in _iter_fields(sv):
                        if tw == 1:
                            d = struct.unpack("<d", tv)[0]
                            if tf == 1:
                                md.tps_1m = d
                            elif tf == 2:
                                md.tps_5m = d
                            elif tf == 3:
                                md.tps_15m = d
                elif sf == 5 and sw == 2:  # Mspt
                    for mf, mw, mv in _iter_fields(sv):
                        if mw == 2:
                            if mf == 1:
                                md.mspt_1m = _decode_rolling_average(mv)
                            elif mf == 2:
                                md.mspt_5m = _decode_rolling_average(mv)
                elif sf == 7 and sw == 0:
                    md.player_count = int(sv)
                elif sf == 8 and sw == 2:
                    md.world = _decode_world_stats(sv)
    return md


def _decode_stack_node(buf: memoryview) -> StackTraceNode:
    n = StackTraceNode()
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 3 and wtype == 2:
            n.class_name = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 4 and wtype == 2:
            n.method_name = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 5 and wtype == 0:
            n.parent_line_number = _to_signed32(int(val))
        elif fnum == 6 and wtype == 0:
            n.line_number = _to_signed32(int(val))
        elif fnum == 7 and wtype == 2:
            n.method_desc = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 8:
            if wtype == 2:
                n.times.extend(_decode_packed_doubles(val))
            elif wtype == 1:
                n.times.append(struct.unpack("<d", val)[0])
        elif fnum == 9:
            if wtype == 2:
                n.children_refs.extend(_decode_packed_varints(val))
            elif wtype == 0:
                n.children_refs.append(int(val))
    n.total_time = sum(n.times)
    return n


def _decode_thread_node(buf: memoryview) -> ThreadNode:
    t = ThreadNode()
    for fnum, wtype, val in _iter_fields(buf):
        if fnum == 1 and wtype == 2:
            t.name = bytes(val).decode("utf-8", errors="replace")
        elif fnum == 3 and wtype == 2:
            t.children.append(_decode_stack_node(val))
        elif fnum == 4:
            if wtype == 2:
                t.times.extend(_decode_packed_doubles(val))
            elif wtype == 1:
                t.times.append(struct.unpack("<d", val)[0])
        elif fnum == 5:
            if wtype == 2:
                t.children_refs.extend(_decode_packed_varints(val))
            elif wtype == 0:
                t.children_refs.append(int(val))
    t.total_time = sum(t.times)
    # Compute self_time for each node.
    nodes = t.children
    for node in nodes:
        child_sum = sum(nodes[idx].total_time for idx in node.children_refs if 0 <= idx < len(nodes))
        node.self_time = max(0.0, node.total_time - child_sum)
    return t


def decode_sampler_data(raw_bytes: bytes) -> SamplerData:
    if len(raw_bytes) >= 2 and raw_bytes[0] == 0x1F and raw_bytes[1] == 0x8B:
        raw_bytes = gzip.decompress(raw_bytes)
    sd = SamplerData()
    for fnum, wtype, val in _iter_fields(raw_bytes):
        if fnum == 1 and wtype == 2:
            sd.metadata = _decode_metadata(val)
        elif fnum == 2 and wtype == 2:
            sd.threads.append(_decode_thread_node(val))
        elif fnum == 3 and wtype == 2:
            k, v = _decode_str_str_map_entry(val)
            sd.class_sources[k] = v
        elif fnum == 4 and wtype == 2:
            k, v = _decode_str_str_map_entry(val)
            sd.method_sources[k] = v
        elif fnum == 5 and wtype == 2:
            k, v = _decode_str_str_map_entry(val)
            sd.line_sources[k] = v
    return sd


# ---------------------------------------------------------------------------
# Fetching
# ---------------------------------------------------------------------------

def extract_profile_id(target: str) -> str:
    target = target.strip()
    m = re.search(r"(?:spark|bytebin)\.lucko\.me/([A-Za-z0-9_-]+)", target)
    if m:
        return m.group(1)
    if re.fullmatch(r"[A-Za-z0-9_-]{4,32}", target):
        return target
    raise ValueError(f"Could not extract Spark profile ID from: {target}")


def fetch_bytebin(profile_id: str) -> bytes:
    url = f"{BYTEBIN_BASE}{profile_id}"
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": USER_AGENT,
            "Accept-Encoding": "gzip",
        },
        method="GET",
    )
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            data = resp.read()
            encoding = (resp.headers.get("Content-Encoding") or "").lower()
            if encoding == "gzip" or (len(data) >= 2 and data[0] == 0x1F and data[1] == 0x8B):
                data = gzip.decompress(data)
            return data
    except urllib.error.HTTPError as exc:
        raise RuntimeError(f"HTTP {exc.code} fetching {url}: {exc.reason}") from exc


# ---------------------------------------------------------------------------
# Analysis helpers
# ---------------------------------------------------------------------------

def resolve_source(sd: SamplerData, node: StackTraceNode) -> str:
    if node.line_number > 0 and sd.line_sources:
        src = sd.line_sources.get(f"{node.class_name};{node.line_number}")
        if src:
            return src
    if node.method_desc and sd.method_sources:
        src = sd.method_sources.get(f"{node.class_name};{node.method_name};{node.method_desc}")
        if src:
            return src
    if sd.class_sources:
        src = sd.class_sources.get(node.class_name)
        if src:
            return src
    return ""


def short_class(cls: str) -> str:
    return cls.rsplit(".", 1)[-1] if "." in cls else cls


def format_node(node: StackTraceNode, src: str = "", full_class: bool = False) -> str:
    cname = node.class_name if full_class else short_class(node.class_name)
    label = f"{cname}.{node.method_name}()"
    if src:
        label += f" [{src}]"
    return label


def compute_mod_totals(sd: SamplerData, thread: ThreadNode) -> List[Tuple[str, float, float]]:
    """Return [(mod_id, total_time, self_time)] sorted by total_time desc."""
    nodes = thread.children
    mod_total: Dict[str, float] = collections.defaultdict(float)
    mod_self: Dict[str, float] = collections.defaultdict(float)

    def dfs(idx: int, active_mods: Set[str]) -> None:
        node = nodes[idx]
        src = resolve_source(sd, node)
        added = False
        if src:
            mod_self[src] += node.self_time
            if src not in active_mods:
                mod_total[src] += node.total_time
                active_mods.add(src)
                added = True
        for cidx in node.children_refs:
            if 0 <= cidx < len(nodes):
                dfs(cidx, active_mods)
        if added:
            active_mods.remove(src)

    active: Set[str] = set()
    for root in thread.children_refs:
        if 0 <= root < len(nodes):
            dfs(root, active)

    rows = [(m, tot, mod_self.get(m, 0.0)) for m, tot in mod_total.items()]
    rows.sort(key=lambda r: r[1], reverse=True)
    return rows


def compute_flat_view(
    sd: SamplerData, thread: ThreadNode
) -> Tuple[List[Tuple[str, str, float, float]], List[Tuple[str, str, float, float]]]:
    """Return (by_self, by_total) where each item is (key, mod, total_time, self_time)."""
    nodes = thread.children
    totals: Dict[str, float] = collections.defaultdict(float)
    selfs: Dict[str, float] = collections.defaultdict(float)
    mods: Dict[str, str] = {}

    def dfs(idx: int, active_methods: Set[str]) -> None:
        node = nodes[idx]
        key = f"{node.class_name}.{node.method_name}"
        if key not in mods:
            mods[key] = resolve_source(sd, node)
        selfs[key] += node.self_time
        added = False
        if key not in active_methods:
            totals[key] += node.total_time
            active_methods.add(key)
            added = True
        for cidx in node.children_refs:
            if 0 <= cidx < len(nodes):
                dfs(cidx, active_methods)
        if added:
            active_methods.remove(key)

    active: Set[str] = set()
    for root in thread.children_refs:
        if 0 <= root < len(nodes):
            dfs(root, active)

    rows = [(k, mods.get(k, ""), totals[k], selfs[k]) for k in totals]
    by_self = sorted(rows, key=lambda r: r[3], reverse=True)
    by_total = sorted(rows, key=lambda r: r[2], reverse=True)
    return by_self, by_total


def print_summary(sd: SamplerData, source_label: str) -> None:
    md = sd.metadata
    engine_names = {0: "unknown", 1: "java", 2: "async"}
    duration_s = (md.end_time - md.start_time) / 1000.0 if md.end_time > md.start_time else 0.0
    start_str = (
        datetime.datetime.fromtimestamp(md.start_time / 1000.0, tz=datetime.timezone.utc).strftime(
            "%Y-%m-%d %H:%M:%S UTC"
        )
        if md.start_time
        else "unknown"
    )
    print(f"=== Spark Profile: {source_label} ===")
    print(
        f"Platform : {md.platform_name} {md.platform_version} (MC {md.mc_version}, Spark {md.spark_version})"
    )
    print(
        f"Captured : {start_str} | duration={duration_s:.1f}s | ticks={md.number_of_ticks} "
        f"| interval={md.interval}us | engine={engine_names.get(md.sampler_engine, str(md.sampler_engine))}"
    )
    print(
        f"Players  : {md.player_count} | TPS (1m/5m/15m): "
        f"{md.tps_1m:.2f} / {md.tps_5m:.2f} / {md.tps_15m:.2f}"
    )
    if md.mspt_1m:
        m = md.mspt_1m
        print(
            f"MSPT 1m  : min={m.min:.1f}ms  med={m.median:.1f}ms  mean={m.mean:.1f}ms  "
            f"95p={m.p95:.1f}ms  max={m.max:.1f}ms"
        )
    if md.mspt_5m:
        m = md.mspt_5m
        print(
            f"MSPT 5m  : min={m.min:.1f}ms  med={m.median:.1f}ms  mean={m.mean:.1f}ms  "
            f"95p={m.p95:.1f}ms  max={m.max:.1f}ms"
        )
    print(f"Threads  : {len(sd.threads)} total")
    for t in sorted(sd.threads, key=lambda x: x.total_time, reverse=True)[:8]:
        print(f"  - {t.name}: {t.total_time:.1f}ms ({len(t.children)} nodes)")


def print_world_stats(sd: SamplerData, top_n: int = 20) -> None:
    ws = sd.metadata.world
    if not ws:
        print("\n[No world statistics present in profile]")
        return
    print(f"\n=== World Statistics (total entities: {ws.total_entities}) ===")
    for w in sorted(ws.worlds, key=lambda x: x.total_entities, reverse=True):
        print(f"  World {w.name}: {w.total_entities} entities across {len(w.chunks)} loaded chunks")
    print(f"\nTop {top_n} Entity Types:")
    for ename, cnt in sorted(ws.entity_counts.items(), key=lambda x: x[1], reverse=True)[:top_n]:
        print(f"  {cnt:5d}  {ename}")
    all_chunks: List[Tuple[str, ChunkStats]] = []
    for w in ws.worlds:
        for c in w.chunks:
            all_chunks.append((w.name, c))
    all_chunks.sort(key=lambda x: x[1].total_entities, reverse=True)
    print("\nTop 10 Chunks by Entity Count:")
    for wname, c in all_chunks[:10]:
        top_e = ", ".join(
            f"{k.split('.')[-1]}={v}"
            for k, v in sorted(c.entity_counts.items(), key=lambda x: x[1], reverse=True)[:4]
        )
        print(
            f"  {c.total_entities:4d}  {wname} chunk({c.x}, {c.z}) [block {c.x*16}, {c.z*16}]  {top_e}"
        )


def select_thread(sd: SamplerData, requested: Optional[str]) -> ThreadNode:
    if not sd.threads:
        raise RuntimeError("Profile contains 0 threads (empty profile — on Java 25, use --force-java-sampler).")
    if requested:
        req_low = requested.lower()
        for t in sd.threads:
            if t.name.lower() == req_low:
                return t
        for t in sd.threads:
            if req_low in t.name.lower():
                return t
        raise RuntimeError(
            f"Thread '{requested}' not found. Available: {[t.name for t in sd.threads[:15]]}"
        )
    for preferred in ("Server thread", "Render thread"):
        for t in sd.threads:
            if t.name == preferred:
                return t
    return max(sd.threads, key=lambda x: x.total_time)


def print_tree(
    sd: SamplerData,
    thread: ThreadNode,
    max_depth: int,
    min_pct: float,
    full_class: bool = False,
) -> None:
    nodes = thread.children
    total = thread.total_time or 1.0
    print(f"\n=== Call Tree: {thread.name} (depth<={max_depth}, min_pct>={min_pct:.2f}%) ===")

    def walk(idx: int, depth: int) -> None:
        node = nodes[idx]
        pct = 100.0 * node.total_time / total
        if pct < min_pct:
            return
        self_pct = 100.0 * node.self_time / total
        src = resolve_source(sd, node)
        indent = "  " * depth
        self_str = f" (self {self_pct:.2f}%)" if self_pct >= 0.25 else ""
        print(f"{indent}{pct:6.2f}%{self_str}  {format_node(node, src, full_class)}")
        if depth >= max_depth:
            return
        kids = sorted(
            (c for c in node.children_refs if 0 <= c < len(nodes)),
            key=lambda c: nodes[c].total_time,
            reverse=True,
        )
        for c in kids:
            walk(c, depth + 1)

    roots = sorted(
        (r for r in thread.children_refs if 0 <= r < len(nodes)),
        key=lambda r: nodes[r].total_time,
        reverse=True,
    )
    for r in roots:
        walk(r, 0)


def print_search(
    sd: SamplerData,
    thread: ThreadNode,
    query: str,
    depth_limit: int,
    min_pct: float,
    limit: int = 20,
    full_class: bool = False,
) -> None:
    nodes = thread.children
    total = thread.total_time or 1.0
    q = query.lower()

    # Build parent index for caller attribution.
    parents: Dict[int, List[int]] = collections.defaultdict(list)
    for i, node in enumerate(nodes):
        for c in node.children_refs:
            parents[c].append(i)

    matches: List[int] = []
    for i, node in enumerate(nodes):
        src = resolve_source(sd, node)
        haystack = f"{node.class_name}.{node.method_name} [{src}]".lower()
        if q in haystack and (100.0 * node.total_time / total) >= min_pct:
            matches.append(i)

    matches.sort(key=lambda i: nodes[i].total_time, reverse=True)
    print(
        f"\n=== Search '{query}' in {thread.name} "
        f"({len(matches)} matching nodes >= {min_pct:.2f}%, showing top {min(limit, len(matches))}) ==="
    )

    def walk_sub(idx: int, depth: int) -> None:
        node = nodes[idx]
        pct = 100.0 * node.total_time / total
        if pct < min_pct:
            return
        self_pct = 100.0 * node.self_time / total
        src = resolve_source(sd, node)
        indent = "  " * depth
        self_str = f" (self {self_pct:.2f}%)" if self_pct >= 0.2 else ""
        print(f"{indent}{pct:6.2f}%{self_str}  {format_node(node, src, full_class)}")
        if depth >= depth_limit:
            return
        kids = sorted(
            (c for c in node.children_refs if 0 <= c < len(nodes)),
            key=lambda c: nodes[c].total_time,
            reverse=True,
        )
        for c in kids:
            walk_sub(c, depth + 1)

    for idx in matches[:limit]:
        p_names = [
            f"{short_class(nodes[p].class_name)}.{nodes[p].method_name}()"
            for p in parents.get(idx, [])[:2]
        ]
        caller_str = f"  <- {', '.join(p_names)}" if p_names else "  <- <root>"
        print(f"\n--- Node #{idx}{caller_str} ---")
        walk_sub(idx, 0)


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(
        description="Fetch and decode Spark profiler reports directly from bytebin.lucko.me."
    )
    parser.add_argument(
        "target",
        help="Spark URL (https://spark.lucko.me/<id>), bytebin URL, profile ID, or local file path (with --file).",
    )
    parser.add_argument("--file", action="store_true", help="Read protobuf from local file instead of bytebin.")
    parser.add_argument("--save", metavar="PATH", help="Save fetched (decompressed) protobuf to PATH.")
    parser.add_argument("--thread", default=None, help="Thread name to analyze (default: Server thread).")
    parser.add_argument("--mods", type=int, default=25, help="Number of top mods/sources to show (default: 25).")
    parser.add_argument("--flat", type=int, default=25, help="Number of top flat-view methods to show (default: 25).")
    parser.add_argument("--tree-depth", type=int, default=0, help="Print call tree down to this depth (default: 0 = off).")
    parser.add_argument("--min-pct", type=float, default=0.5, help="Minimum %% threshold for tree/search (default: 0.5).")
    parser.add_argument("--search", default=None, help="Search nodes by class/method/mod substring and print subtrees.")
    parser.add_argument("--search-depth", type=int, default=4, help="Subtree depth for --search (default: 4).")
    parser.add_argument("--search-limit", type=int, default=15, help="Max matching nodes for --search (default: 15).")
    parser.add_argument("--world", action="store_true", help="Include world/entity/chunk statistics.")
    parser.add_argument("--full-class", action="store_true", help="Print full package names in tree/search.")
    args = parser.parse_args(argv)

    if args.file or os.path.isfile(args.target):
        with open(args.target, "rb") as f:
            raw = f.read()
        label = args.target
    else:
        pid = extract_profile_id(args.target)
        raw = fetch_bytebin(pid)
        label = f"https://spark.lucko.me/{pid}"
        if args.save:
            with open(args.save, "wb") as f:
                f.write(raw)

    sd = decode_sampler_data(raw)
    print_summary(sd, label)

    if args.world:
        print_world_stats(sd)

    thread = select_thread(sd, args.thread)
    total = thread.total_time or 1.0

    if args.search:
        print_search(
            sd,
            thread,
            args.search,
            depth_limit=args.search_depth,
            min_pct=args.min_pct,
            limit=args.search_limit,
            full_class=args.full_class,
        )
        return 0

    if args.mods > 0:
        mods = compute_mod_totals(sd, thread)
        print(f"\n=== Top {min(args.mods, len(mods))} Mods / Sources ({thread.name}) ===")
        print(f"  {'Total%':>7}  {'Self%':>7}  Source")
        for m, tot, slf in mods[: args.mods]:
            print(f"  {100.0*tot/total:6.2f}%  {100.0*slf/total:6.2f}%  {m}")

    if args.flat > 0:
        by_self, by_total = compute_flat_view(sd, thread)
        print(f"\n=== Flat View: Top {args.flat} by Self Time ({thread.name}) ===")
        print(f"  {'Self%':>7}  {'Total%':>7}  {'Mod':<24}  Method")
        for key, mod, tot, slf in by_self[: args.flat]:
            print(f"  {100.0*slf/total:6.2f}%  {100.0*tot/total:6.2f}%  {mod:<24}  {key}")

        print(f"\n=== Flat View: Top {args.flat} by Total Time ({thread.name}) ===")
        print(f"  {'Total%':>7}  {'Self%':>7}  {'Mod':<24}  Method")
        for key, mod, tot, slf in by_total[: args.flat]:
            print(f"  {100.0*tot/total:6.2f}%  {100.0*slf/total:6.2f}%  {mod:<24}  {key}")

    if args.tree_depth > 0:
        print_tree(sd, thread, args.tree_depth, args.min_pct, full_class=args.full_class)

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
