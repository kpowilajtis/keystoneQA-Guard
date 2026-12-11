# Agent instructions

keystoneqa-guard is a Java 17 library that runs as a JUnit Platform test engine (`keystoneqa-guards`) and guards
test projects against drift. Maintainer documentation is in [docs/development.md](docs/development.md).

## Project knowledge: the wiki

[`wiki/`](wiki/index.md) is an LLM-maintained knowledge base compiled from this repository: an overview, one page per
guard, component, concept, design decision and known trap, all cross-linked.

- Before working on the code, read [`wiki/index.md`](wiki/index.md) and the pages relevant to the task; it is faster
  than rediscovering the codebase.
- To change the wiki, follow [`wiki/AGENTS.md`](wiki/AGENTS.md) (page format and the ingest, query and lint
  workflows).
- When your change alters documented behaviour, ingest the changed sources into the wiki in the same change:
  `python wiki/tools/wiki.py status` lists them.

## Build

```bash
mvn spotless:apply   # format
mvn verify           # unit tests, Javadoc, SBOM and the integration tests in src/it
python wiki/tools/wiki.py lint
```
