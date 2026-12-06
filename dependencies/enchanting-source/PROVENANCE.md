# Immutable provider compile-input reference

Source: heatwaveqc/Too-Much-Magic-Modpack @ 7d2544a5d61ce0817010724b1926d1416ba81c11.
Original pack.toml and index.toml are retained byte-identically solely as the reviewed hash-chain proof for the eight selected provider metafiles. No other pack files or mod JARs are copied or installed. Product builds need no TMM checkout. This is not a pack manifest or runtime roster; only eight reviewed compile pins are fetched. Existing provider ABI checks and digest rules remain unchanged.

| Source path | Git blob |
|---|---|
| pack.toml | d1e6c21c133d0b496c23de93c023ff0aa0615fbf |
| index.toml | 57c9615b489fa3902089a400cdf6a190d2a7f510 |
| mods/apotheosis.pw.toml | 0a30251972f008e26c6034ee37d733377797750d |
| mods/apothic-enchanting.pw.toml | 585e076e76f72a05b3022d6c51f67e14135b92ab |
| mods/apothic-attributes.pw.toml | 07f2f41969bf65c3a8e22c59981c9aece51212b0 |
| mods/placebo.pw.toml | 21de0d0288f4b5d0d79e82e693e012dca7ddf13b |
| mods/improvable-skills.pw.toml | 00fd2e63ee13d49dfbbc17bd5f73121e77a3951f |
| mods/hammer-lib.pw.toml | 73d7884b668d24be938e59977c4144807e9106aa |
| mods/occultism.pw.toml | 2069808bbd7c5eef2e753e6bd1eddef666f2594a |
| mods/eidolon-repraised.pw.toml | 6e3b0b416ff8ac83278fae027ecb1b1a7ad7d482 |

## 2026-12-04 enchanting activation candidate
Exact staged TMM #1036 head `b70a63a2eef4d694ac032d5ad3f97cc9dfdeedee`: seven existing provider index digests unchanged; HammerLib selected 21.1.32 (old 21.0.17). Copy exact candidate pack/index and HammerLib metafile, preserve existing eight-input verification. TMM selection provisional, no installed cutover.
