# Gilded — owner-approved balance revision, 2026-12-05

Supersedes the November 22 ordinary balance and six-rank sovereign proposal. **100 ordinary one-point purchases, followed by one single-point capstone (101 total)**. No legacy native level-20 prerequisite. All 100 ordinary ranks must be purchased first. Preserve free baseline and explicit source gates.

| Ordinary skill | Ranks | Maximum benefit |
|---|---:|---|
| Fortune Mastery | 7 | +7 virtual Fortune, +10 including free +3 |
| Looting Mastery | 7 | +7 virtual Looting, +10 including free +3 |
| All That Glitters | 3 | +3 virtual Fortune on qualifying gold/diamond blocks |
| Lasting Gilt | 5 | +5 virtual Unbreaking on gold and Netherite |
| Golden Renewal | 5 | 50% shorter repair interval |
| Gilded Grip Mastery | 4 | +100% scoped mining speed |
| Metallurgist | 4 | +100% gold melee damage vs hostile mobs |
| Piglin Diplomacy | 5 | 75% shorter legitimate barter wait |
| Barter Acumen | 4 | 50% exploding full native barter roll; 12.5pp/rank; independent chain per original native response; 64 bonus rolls total safety ceiling per paid batch |
| Hoglin Pursuit | 4 | +200% scoped gold melee vs Hoglin/Zoglin |
| Warband Camaraderie | 5 | 50% ordinary physical resistance near two calm Piglins/Brutes in Nether |
| Lava Angler | 5 | 75% shorter legal lava wait |
| Magma Linecraft | 4 | 100% chance avoid one rod damage on legitimate lava catch |
| Ember Salvage | 4 | +40 percentage points original legal treasure probability (handler pending) |
| Gold Nourishment | 4 | 8 HP on real golden food, 10s cooldown; server restart reset approved |
| Nether Forager | 3 | +150% non-golden Nether food saturation, vanilla cap |
| Nether Affinity | 5 | +100% grounded movement on Nether rock/soil in Nether |
| Basalt Footing | 4 | native fall immunity on basalt/blackstone in Nether |
| Molten Reflex | 4 | 40% projectile dodge in Nether after free Undying Ember |
| Prospector's Practice | 4 | +200% original eligible gold mining MXP (handler pending) |
| Ashen Resolve | 3 | +150% healing received below half HP in Nether |
| Glittering Luck | 4 | +4 Luck |
| Golden Penetration | 3 | 30% enemy armor penetration with golden sword/axe, full gold and Nether |
| **Ordinary** | **100** | |
| **Gilded Sovereign** | **1** | **50% damage reduction, +150% melee and crossbow damage, Royal Authority, only while wearing four genuine golden armor pieces** |

Capstone does not require Nether or gold weapon. Preserve native bypass-invulnerability rules. Source implementation currently handles native direct melee and crossbow-fired arrows (fireworks require separate projectile provenance). Royal Authority responds to genuine damage by hostile mobs or non-Gilded player attackers within 16 blocks; genuine calm adult Piglins/Brutes with line of sight and attack permission, no existing anger or retaliation, receive bounded native brain targets. Owner clarification 2026-12-05: PvP retaliation explicitly included; all joined Gilded players are exempt from Royal Authority recruitment, regardless of armor, rank or capstone ownership. Native PvP permissions and creative/spectator protection remain intact; no forced faction betrayal, permanent ownership or clearing unrelated memories. Already-started native defense may finish normally after armor removed; no new orders without full gold. These are implementation choices for QA/owner review, not broadened owner requirements. Actual runtime behavior unverified. Full candidate inactive until missing ordinary nodes, exact provider adapters, unified MXP and rank gate validation, client prediction, native test and handoff. Legacy free fire immunity progression gate unchanged pending separate decision.

## Continued implementation

All 100 ordinary and one capstone ranks now represented in inactive candidate. Golden Penetration uses original armor input; NDU 3.3 bytecode adapter uses its own private timers and attached-entity field; Ember Salvage scopes one genuine native category choice and verifies loaded root/pool shape, preserving category entries and their functions; unsupported datapack shapes remain native. Prospector uses existing source-specific economy modifier, candidate values 10 MXP/ore and 5/catch copied from old native nominal activity values for review (not a second award path). Actual economy adoption and candidate parsing remain required before activation. All ordinary skill maxima required explicitly for capstone purchase and live effect.

## Final challenge and bundling correction (owner 2026-12-05)

Undying Ember is a zero-point challenge for becoming a genuine Gilded Lich (Goety or JAWR); only active lichdom receives native lava damage immunity. No legacy level18, no universal fire immunity. Molten Reflex is a normal Nether skill without lich gate. Use shared MXP for all paid ranks; retain free Unbreaking stage8/12 as 35/55 invested points via five-point mastery stage projection, pending owner verification of this migration choice. Native curve no longer installed; old 50/250 ore milestones preserved as fixed MXP; activity base 10/5 remains proposed default. Bundled path/test and all referenced tags; no pack cutover. Source compatibility and gameplay remain separate.

## Owner Unbreaking correction

Convert the old three automatic Unbreaking ranks into a three-rank paid skill (+1 virtual enchantment level per rank, gold and Netherite). Fund them by reducing Golden Penetration from six ranks to three, still 10% per rank. No automatic Unbreaking or mastery-stage projection. Existing Lasting Gilt five paid Unbreaking ranks overlap the new skill; preserve those approved ranks until owner resolves the duplication rather than inventing a replacement trait. Total ordinary budget remains 100; capstone requires all 23 ordinary skills at their new maxima.

## Owner clarification — final durability and Fortune allocation

The previous Unbreaking conversion is superseded. Keep Lasting Gilt (five purchased ranks, +1 virtual Unbreaking per rank, gold/Netherite held equipment and armor), and replace the new three-rank Unbreaking with All That Glitters. Same native held-tool and Silk Touch rules as general Fortune, dedicated extensible tag of vanilla gold/deepslate/nether gold ore, diamond/deepslate diamond ore and gilded blackstone. Scoped +3 stacks with innate +3 and general paid +7 (13 virtual total only on qualifying blocks; ordinary cap remains 10). Native loot controls the actual yield. Golden Penetration stays three ranks/30%; Glittering Luck stays four. 100 ordinary ranks plus capstone, all 23 ordinary skill maxima required. No remaining post-initiation legacy level unlocks.

## Crossbow rocket damage completion

Native CrossbowItem.createProjectile(Level, LivingEntity, ItemStack, ItemStack, boolean): Projectile (1.21.1 NeoForge mapped signature) marks only returned genuine crossbow-fired FireworkRocketEntity with matching server player owner, native shot-at-angle flag and exact vanilla crossbow/firework ammunition. Store launch owner in NeoForge persistent entity data, never on ammo or current held weapon. CoreDamageRuntime adds the same +150% capstone contribution once per actual FIREWORKS damage event, requiring same owner, live full gold and active capstone. Native explosion geometry, firework payload, damage falloff, ammunition, multishot and ordinary/elytra/dispenser/Ars fireworks unchanged. No extra explosion or separate skill. Existing spell carrier potency path independent. Native self-splash remains subject to the same damage rules, not a new immunity. Mapped signature verified; actual transformed hook, chunk reload, multi-target and PvP gameplay require runtime QA.

## Shared barter blessing and final review corrections

Owner decision: use Relics 0.12.9's native NEAREST_VISIBLE_PLAYER brain memory, not thrower or ingot attribution. Piglin Diplomacy samples the nearest eligible visible player at actual accepted gold payment; Barter Acumen samples again at actual native reward delivery. Any mixed, shared, or dispenser-provided gold can benefit; no per-item tags, scans, payer identity, or persistent barter receipt cache. Keep native accepted payment/admiration and adult gold-consuming barter completion guards, original native recipient, one bounded bonus chain per original response, total 64 extra rolls per native batch; do not alter Relics XP or metrics. A different nearest player can change eligibility between pickup and delivery by design. Server-only fishing tick cache guard closes integrated client/server race. Full bundled purchase/refund regression funds exactly 101 points, denies cap at 99, buys cap after all 100 ordinary purchases, and preserves completed free challenge across respec. Native runtime QA separate.
