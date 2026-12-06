# Arcane Reconstruction — reusable resource-funded healing

Refs Progression #1 / TMM #994. Governance c4c1e7a7026f5e1a959e38566e799edd667f3fd8. Source-only independent branch during owner no-CI/no-merge hold, based on d9f028b89ca0df73ea56391bff3104feb1040c2a. Existing PersonalManaRegistry and exact pinned native adapters are reused; no new dependency or wallet. Explicit resource selector is not shield discovery, does not fall back to another pool, and preserves existing ANS authoritative physical routing. Shared native debit does not award shield MXP, fake cast receipts, or item payment. Shield path retains original MXP behavior.

Inactive provider-neutral product example (not installed). Owner decision 2026-12-06: TMM overrides the target to `mahoutsukai:personal_mana`; the shipped TMM default must use Mahou's actual personal reservoir, not Iron or ANS. Keep the same cost and rank schedule. Pack-owned override/cutover is pending the complete reviewed tree and installed Progression artifact. The generic example below illustrates the original Iron configuration, not the TMM default.
```json
{
  "id": "tyr_progression:lich/arcane_reconstruction",
  "title": "Arcane Reconstruction",
  "lane": "Immortality",
  "max_rank": 10,
  "base_cost": 1,
  "step_cost": 0,
  "eligibility": {"type":"flag","id":"tyr_progression:archlich"},
  "activation": {"mode":"toggle"},
  "effects": [{
    "type":"resource_funded_healing",
    "target":"irons_spellbooks:mana",
    "per_rank":0.5,
    "params":{"cost_per_hp":10,"interval_ticks":20,"max_hp_per_second":5}
  }]
}
```

Generic capability uses native HP per second, cost per actual funded HP, pulse interval and configurable rate ceiling; ordinary ownership, eligibility and toggles are separate from mechanics. Alternative existing adapter IDs: ars_nouveau:mana, psi:personal, mahoutsukai:personal_mana, rootsclassic:terra. Unknown/unavailable providers suspend healing. Iron and Ars currently require the supported ANS group, whose unified mode resolves the authoritative physical pool; no promise of standalone Iron support or a separate mirrored mana bar. Other resource systems require their own verified native adapter.

No full-health debit, partial balance funds proportional health, integer pools round down rather than overpay, no catch-up, no native spell casting. The NeoForge LivingHealEvent is posted once before debit; cancellation or reduced amount limits the quote, and active effect/health/resource identity are rechecked after callbacks. Direct native setHealth commits the funded amount without a second event. Review compatibility with providers that hook heal() directly (not merely LivingHealEvent); native debit is synchronous but lacks a rollback/refund API, so exceptional provider-side mutations and float rounding can consume resource without the exact expected healing. No claim of transactional perfection. Integer pools may leave a sub-quantum health deficit. Runtime acceptance: full and nearly full HP, cancel/reduce/increase event, exact cost, partial/empty pool, toggle/cure/relog, fake player, ANS unified/separate, native provider absence, concurrent resource shield, no shield MXP, integer/float precision. Pure regression tests authored, not executed. No live tree, CI, PR or merge.
