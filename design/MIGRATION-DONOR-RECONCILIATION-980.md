# Progression migration donor reconciliation — 2026-12-01

Owner-directed consolidation before upstream source transfer; this is a migration candidate, not an integration-ready merge into installed TMM. Exact code head b76f1ee1bc75b806bf1fd2c77ea63d334c8b99bc; current dev/progression cb83c09c6b12b6ef4c9dd247d0e50425b471b69e. Main policy 55664766139dfa75f1baed1ac573a43a2a3d44b7. Destination policy PRs TMM #1011, Tyr-Progression #2, Tyr-Library #5 await review; source transfer not performed.

## Incorporated slices

- #882 already integrated into dev/progression: registered curio_slot_capacity in UtilitySchemas, captured indexed Curios/attribute selections and settled native Curios before attributes, explicit economy catalog for first-book replay. Preserved all other base additions, tests, Core data and mixins. Candidate 2f241165 all relevant quick checks PASS.
- #978 exact independently reviewed 58-path candidate included in isolated branch, no pack activation. Candidate d741b4e all relevant quick checks PASS. Designated integration writer subsequently merged #978 to dev/progression cb83c09c6b12b6ef4c9dd247d0e50425b471b69e; zero file delta from this candidate's incorporated #978 ancestry. No independent shared-branch merge by this writer.
- #859 22-path UI candidate incorporated via exact blobs and strictly matched hunks on four shared files; module/shared/source checks PASS at 3c67804. Policy audit FAILED prospective merge parents mismatch as base advanced, not a canonical pointer content failure; refresh exact combined evidence. No gameplay claim.
- #866 103 presentation-only metadata field changes replayed by stable row ID on current Monk tree, retaining companion tools, harvest selector and all nonpresentation fields. Live/draft copies byte-identical. Candidate b76f1ee1bc75b806bf1fd2c77ea63d334c8b99bc fresh checks pending at inspection.
- #845 and prior #682/#695 #328 enchanting/anvil stack: user reassigned to Progression. [Exact staged source manifest](migration-inputs/enchanting-328/manifest.json), 53 selected feature files + 13 mixed/reference files (66/66 blob/mode readback matches). Non-runtime staging only; no Economy module exists in dev/progression, no wholesale PR retarget or duplicate executable mixins. Port the entire reviewed feature into Tyr-Progression with native provider authority, existing IDs/keys and separate installed cutover. Split mixed EconomyMod/plugin/lang/config/build entries; preserve unrelated shop/economy features. Check dependency closure and exact ABI. #845 standalone Economy module CI was green; not combined/new-product evidence. #328 native acceptance obligations preserved.

## Live open source inventory

27 relevant open donor PRs at this snapshot (excluding #983); includes direct and stacked sources and #845. Exact heads, base SHA, title, draft state, disposition and next action in [machine-readable inventory](MIGRATION-DONORS-980.json). Changes after this snapshot require refresh. No blanket merging unfinished branches, no stale central validator restores, no donor closures or retirement.

| PR | Disposition | Destination / next action |
|---|---|---|
| [#964](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/964) | stacked semantic port required | Progression: Advanced harvest generation, #859 base; #874 consumes; preserve integrated companion tools and presentation |
| [#953](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/953) | stacked semantic port required | Progression: Personal mana capacity/recovery, #836 parent; coordinate #940 |
| [#950](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/950) | stacked semantic port required | Progression: Maximum affinity groups, #884 parent |
| [#949](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/949) | semantic port required | Progression: Owned equipment exclusion; use registered schema and AttributeRuntime/active eligibility; #874 graduation and Curios safety |
| [#947](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/947) | semantic port required | Progression: Dodge counter triggered by verified CoreDamageRuntime settlement, native authorization, cooldown; do not restore EffectRuntime body |
| [#946](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/946) | port dependency to standalone | Progression + Library: Old standards source composite pin superseded by standalone Library; preserve BloodCuisine discoverability and API, do not adopt old library twice |
| [#944](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/944) | stacked semantic port required | Progression: Native woodland companion/breeding receipt, #876 parent |
| [#940](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/940) | semantic port required | Progression: Resource shield; reconcile #836 native resources, explicit catalog/award settlement and debit dedup |
| [#938](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/938) | semantic port required | Progression: Native flat harvesting/armor pierce; reconcile FormEffectSpec context, HarvestRuntime and #919/#913 |
| [#936](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/936) | semantic port required | Progression: Surface leap action/condition; route via ActiveActions, preserve normal jump/native motion and #931 |
| [#931](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/931) | semantic port required | Progression: Fluid breathing and final native drop routing; preserve Water Breathing and event cancellation ordering |
| [#925](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/925) | semantic port required | Progression + Library candidate: Faction/retaliation; reconcile AffinityRuntime, preserve integrated per-creeper personal friendship #972, evaluate shared factions separately |
| [#924](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/924) | semantic port required | Progression: Thunder Fist native charged chain; schema and native attack witness, #874 config |
| [#919](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/919) | semantic port required | Progression: Environmental predicates, post-armor reduction; coordinate #875 and eligibility audit |
| [#914](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/914) | semantic port required | Progression: Live rank gates; preserve health prerequisite #853, snapshot access and live EffectResolution |
| [#913](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/913) | semantic port required | Progression: Native claw Fortune/Looting/harvest yield; #938/#931 native context, NativeLootBonuses |
| [#884](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/884) | stacked semantic port required | Progression: Signed affinity potency, native Iron adapter; #836 parent |
| [#880](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/880) | stacked semantic port required | Progression: Surface hover and cosmetic forms, #876 parent |
| [#877](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/877) | retain nonshipping/config review | Progression: Sexy Demon candidate; #880/#876/#875, #656 and affinity/magic; no activation before acceptance |
| [#876](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/876) | stacked semantic port required | Progression: Ranked charm and companion bonuses, #875 parent; native success/kill receipts |
| [#875](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/875) | semantic port required | Progression: Burning/wet/saturation/self-damage; register condition and periodic capabilities, prerequisite for #876 |
| [#874](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/874) | retain nonshipping config candidate | Progression: Unlimited Monk draft; depends on #949/#947/#940/#924/#964 and remaining tier/graduation/trials, no automatic activation |
| [#866](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/866) | reconciled in candidate | Progression: Presentation-only metadata replay by stable ID; mechanical parity verified; #859 required; preserve #836 mechanical changes in later port |
| [#859](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/859) | reconciled in candidate | Progression: 22 files; 4 semantic overlaps replayed, new MXP feedback/skill menu; module CI passed on 3c67804, policy prospective parents stale; exact candidate QA pending |
| [#845](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/845) | staged source, not executable | Progression: 53 selected feature files + 13 boundary references; #682/#695 prerequisites, native IS3 authorization and persisted IDs; split Economy registration/mixin/lang/config and verify optional ABI; staged snapshot manifest |
| [#836](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/836) | semantic port required | Progression: 264 paths; core magic/ANS and direct source adapters; shared parser/event contracts, #882 spellbook and #866 Monk metadata must survive; review latest CI and unique scopes |
| [#656](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/pull/656) | semantic port required | Progression: Entity-offering enrollment; PathRegistry/PathJson, verified jewelry provider absent pack, no unapproved dependency |

## Next gate

Reconcile exact base, verify candidate checks, then port remaining coherent features in dependency order. In particular #836 and its children, #875 and companion/cosmetic/Path stack, Dragon native context and #874 prerequisites remain real engineering work. Preserve open refs and existing feature writers; no source closure claim. Original audit A21-01..08 still tracked. Native gameplay and optional dependency matrix remain pending; no full game build, release, runtime pin change or installed-source cutover authorized.
