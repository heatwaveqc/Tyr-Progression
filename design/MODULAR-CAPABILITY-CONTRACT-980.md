# Modular capability contract — #980

## Reload-scoped compilation

Progression retains one trusted Java registration catalog. CapabilityRegistry<H> is game-independent: registration defines how to decode immutable typed configuration and bind a handler, while the host owns actual event delivery. Existing raw handlers use the same catalog. No script execution is introduced.

PathRegistry starts one candidate compilation inside install(), after the existing delayed-tag reload boundary. PathJson uses that candidate for known-type checks, rank schedule opt-in and capability-owned validation. Each distinct effective configuration is bound once in that candidate (each configured rank is validated); identical immutable values may share a stateless binding. Failed per-Path parsing or later cross-reference validation discards the candidate without changing the installed Path/compiled pair. A successful install publishes the accepted paths and compiled handler map together via one volatile immutable Snapshot. Server stop drops that pair. Other legacy PathRegistry catalogs still use existing server-thread installation; this is not a claim of a whole-engine transactional reload.

Dispatch captures that pair once, resolves the current player-owned active effects against its paths and looks up already-bound handlers by effective configuration value. No decode/bind, string parameter parsing by the new seam, lazy insertion or mutable process-wide player cache in dispatch. A missing binding fails closed. The previous active-effect ordering and native eligibility are preserved; no new cancellation or aggregation policy. Legacy built-ins still execute through their original mechanisms. A new registered type is eligible only in a candidate created after registration.

Memory scales with distinct configured effective values in the accepted datapack, including explicit rank schedules, not ticks or players. Bindings must not hold mutable player/world state. Existing active-effect resolution still scans paths and constructs rank-effective values; structural map lookup has a cost, and actual performance/allocations require measurement before migrating hot built-ins.

## Evidence

The first checkpoint's CI failed at compileTestJava because ordinary JUnit lacks Minecraft classes. The revised fixture uses a pure host callback and the exact generic registry, real PathJson parser and ProgressionMath ownership rank resolver; no Minecraft stubs or dependency broadening. Tests exercise new capability extension, parse rejection, rank schedule validation and execution, duplicate registration, raw handler ordering, ownership rank, repeated dispatch without rebinding, candidate replacement and isolation, and late registration. They do not simulate the real server event bus or validate the entire PathRegistry reload in game. Native provider behavior and complete engine lifecycle/aggregation remain future slices. No shipping Path content or balance changed; no full build authorized.
