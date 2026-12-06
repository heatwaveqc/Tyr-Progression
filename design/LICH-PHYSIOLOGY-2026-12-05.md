# Common Lich physiology audit

TMM test/full-integration reference b64165c76eb862415c0797eaa7a0039c3ef2070e.
The designated TMM Drive folder was enumerated directly (267 entries); the exact two JARs were downloaded and SHA-512 matched to the Packwiz pins.

* Goety 3.2.3: LichEvents.onPlayerLichdom supplies food level 17; onLichBreathe is native. LivingEntityMixin.goetyLichInvertedHealAndHarm supplies true at HEAD on isInvertedHealAndHarm for native Lich.
* Forbidden Magic 0.5.37+mc1.21.1: LichdomEvents.tick checks the native attachment; LichdomSoulPoolHandler.updateLichHunger supplies food level 12 and zero saturation, except its native vampire exception. FoodDataMixin prevents food ticking at Lich level >=2. The binary does not reference isInvertedHealAndHarm or InstantaneousMobEffect; its LivingEntityMixin is unrelated. Existing potion-application hooks handle the native effect blacklist, not instantaneous healing/harming inversion.
* Undead neutrality already integrated in Tyr; no duplicate implementation.

Supplement the vanilla inversion predicate at RETURN only for a live native Forbidden Magic Lich on the audited Witchery 0.5.39 / Forbidden Magic 0.5.37 pair. Preserve true returned by vanilla or Goety, and native Goety HEAD cancellation. This is a form rule, not a skill; no point cost. No changes to native hunger, saturation, breathing, other potion effects, rescue costs, death rules, or the wider compatibility workstream (#13). Later provider versions remain unmodified until audited. Runtime form transitions, mixed-provider Lich behavior, healing/harming, ordinary players and actual mixin application require in-game QA. Unit tests verify pure admission and boolean composition only.
