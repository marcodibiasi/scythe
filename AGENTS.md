# Scythe

Distributed, opportunistic HPC system for office networks: harvests idle CPU/RAM across workstations, no dedicated servers. Java 17, Maven, JUnit 5; base package `io.github.marcodibiasi`.

## Commands

- Build: `mvn compile`
- Test: `mvn test`
- Test with the coverage check CI runs (at least 90% of lines): `mvn verify`
- Package: `mvn package`

## Docs

- [Design](docs/design.md) — read when touching node roles, scheduling, preemption/checkpointing, or any functional requirement.
