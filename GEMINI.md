# Autisnautics 1.21 Repository Guidelines

## Git & PR Workflow
- Never commit directly to `main`. Create a feature branch off `main`, commit changes there, push, open a PR with `gh pr create`, and merge via `gh pr merge --merge --delete-branch`.
- Branch from the latest `main` and, before merging, keep CI green and test the change on THEWORKSTATIONTM (see `~/.agents/skills/autisnautics-remote-test`) where it affects gameplay or the client.
- This applies to every change, including docs and agent/automation work, not just code.
- Do not edit `CHANGELOG.md` or cut a release unless explicitly asked.

## Spark Profiler Inspection
- **Always** inspect `spark.lucko.me/<id>` URLs by fetching and decoding the raw protobuf directly from `https://bytebin.lucko.me/<id>` using `python3 tools/spark_inspect.py <url-or-id>`.
- **Never** delegate Spark profile inspection to a browser subagent.
- On Java 25 servers where Spark's `async` engine produces empty profiles, run `/spark profiler start --force-java-sampler --timeout 60`.
