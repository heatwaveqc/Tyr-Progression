# Tyr-Progression — agent bootstrap and local contract

Shared repository: heatwaveqc/Tyr-Development-Standards
Revision: 501e4bb84f58e98f06f31a971c114a20c68111f4
Profile: Minecraft

Before mutations retrieve [shared core](https://github.com/heatwaveqc/Tyr-Development-Standards/blob/501e4bb84f58e98f06f31a971c114a20c68111f4/AGENTS.md), applicable routes and Minecraft profile at the exact revision. Follow shared adoption, engineering, work-management, branch lifecycle, integration and QA rules. If unavailable, stop affected mutations and report. Upgrade the pin only via reviewed PR.

## Local contract
- Purpose: Reusable declarative progression engine, public API, persistence, events, capability handlers and bundled configurable Paths. Owner decision 2026-12-01: complete the modular refactor through migration, not before migration. See #1 and [migration contract](docs/MIGRATION-AND-CONTENT-OWNERSHIP.md). Tyr-Progression owns new engine and standard Path development; TMM retains pack-specific overrides, quests, recipes, policies and integration. Existing TMM implementation remains the installed baseline until reviewed artifact cutover.
- State: migration-first development authorized in isolated reviewed PRs; no release, installed-source cutover or shared-branch merge authority implied. Preserve donor refs until source, unique pending work and acceptance obligations are accounted for. Coordinate with Tyr-Library #4; do not maintain parallel active engine implementations.
- Design: approved decisions in linked GitHub issues and reviewed docs; distinguish proposals. Preserve donor history, licenses, tests, IDs, save compatibility and provenance. No duplicate active implementations.
- Writers: one writer per coherent workstream; owner assigns integration authority. Until delegated, owner approval required for shared-branch merges. Search live work in donor and destination before starting.
- Branches: main is the only permanent branch initially; temporary issue-linked PR branches from main. Keep engine and declarative Path slices independently reviewable. No force pushes or unapproved retirement.
- Checks: documentation review until actual source/build system is migrated; then establish required scoped compilation, tests and exact prospective merge evidence. Do not claim build readiness before verification.
- Runtime/release: no full Minecraft boot, full pack assembly, launcher packaging, publishing or dependency cutover without applicable explicit authorization. Packs consume immutable reviewed versioned artifacts, not floating branches. No secrets in source.
- Work ledger: GitHub issues and linked PRs, using pinned status vocabulary. Label administration must be verified; use exact textual statuses as fallback. No new automation or exceptions authorized.
- Dependency direction: standards govern; library never depends on products; products may depend on approved library artifacts; packs own integration and pack-specific data. Any shared extraction needs demonstrated consumers, narrow contracts, regression evidence and reviewed migration.

Minecraft target for initial migration investigation: 1.21.1 NeoForge; verify exact loader, mappings, Java and dependency versions from donor before selecting build configuration.
