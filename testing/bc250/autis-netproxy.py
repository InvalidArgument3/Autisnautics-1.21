#!/usr/bin/env python3
"""Tiny local HTTP/CONNECT proxy for the test Prism: it passes everything through EXCEPT Microsoft/Xbox
sign-in hosts, which it refuses by dropping the connection.

Why: Prism will only launch (even offline) after it has "refreshed" a Microsoft account that owns
Minecraft. The blades have no real account (and must never use anyone's), so the placeholder account
is refreshed against this proxy; the sign-in call fails as a *network* error, which Prism treats as
"offline" and carries on launching in offline mode instead of popping a modal re-login dialog.

usage: autis-netproxy.py [PORT]   (default 18128, binds 127.0.0.1 only)
"""
import select, socket, socketserver, sys, threading

BLOCK_SUFFIXES = ("login.microsoftonline.com", "login.live.com", "xboxlive.com",
                  "minecraftservices.com", "microsoft.com", "live.com")


def blocked(host):
    host = host.lower().rstrip(".")
    return any(host == s or host.endswith("." + s) for s in BLOCK_SUFFIXES)


def pump(a, b):
    socks = [a, b]
    try:
        while True:
            r, _, x = select.select(socks, [], socks, 120)
            if x or not r:
                return
            for s in r:
                data = s.recv(65536)
                if not data:
                    return
                (b if s is a else a).sendall(data)
    except OSError:
        return


class Handler(socketserver.BaseRequestHandler):
    def handle(self):
        c = self.request
        buf = b""
        try:
            while b"\r\n\r\n" not in buf:
                chunk = c.recv(65536)
                if not chunk:
                    return
                buf += chunk
            head, _, rest = buf.partition(b"\r\n\r\n")
            first = head.split(b"\r\n", 1)[0].decode("latin1")
            method, target, _ver = first.split(" ", 2)
            if method == "CONNECT":
                host, _, port = target.rpartition(":")
                if blocked(host):
                    return                       # drop: shows up as a network error in the client
                up = socket.create_connection((host, int(port or 443)), timeout=30)
                c.sendall(b"HTTP/1.1 200 Connection established\r\n\r\n")
                pump(c, up); up.close()
            else:                                # plain http://host/path
                from urllib.parse import urlsplit
                u = urlsplit(target)
                host, port = u.hostname, u.port or 80
                if blocked(host):
                    return
                up = socket.create_connection((host, port), timeout=30)
                path = (u.path or "/") + (("?" + u.query) if u.query else "")
                lines = [f"{method} {path} HTTP/1.1".encode()] + [
                    l.encode("latin1") if isinstance(l, str) else l
                    for l in head.decode("latin1").split("\r\n")[1:]
                    if not l.lower().startswith("proxy-")]
                up.sendall(b"\r\n".join(lines) + b"\r\n\r\n" + rest)
                pump(c, up); up.close()
        except Exception:
            pass


class Server(socketserver.ThreadingMixIn, socketserver.TCPServer):
    allow_reuse_address = True
    daemon_threads = True


if __name__ == "__main__":
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 18128
    with Server(("127.0.0.1", port), Handler) as srv:
        srv.serve_forever()
