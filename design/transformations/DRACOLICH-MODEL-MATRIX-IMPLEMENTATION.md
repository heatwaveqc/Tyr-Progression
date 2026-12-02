# Dracolich species/body/age implementation

The initial runtime pilot only selected Cave/Center. This matrix extends the same
server-authorized, read-only visual path to Cave, Sea and Forest species and the
five native body IDs: Center, East, North, South and West.

## Rendering

Dragon Survival 2.0.74 supplies one native model resource and selects the
matching animation from the player's current body. TMM keeps those animations,
native body IDs, skin settings and rig untouched. The shared 272-bone model is
assembled from the installed Dragon Survival resource in memory and uses the
rotation-corrected common mesh.

| Species | Early | Mature | Late |
| --- | --- | --- | --- |
| Cave | clean charcoal bone, restrained fissures | deeper fractures and ember seams | ash-worn obsidian, strongest orange fissures |
| Sea | clean salt-pale bone | turquoise patina, coral joints | heavier patina and salt erosion |
| Forest | clean pale bone | scattered moss and lichen | weathered bone with heavier moss/lichen |

Each body variant retains its native animation; species and age select one of
nine diffuse/emissive atlas pairs. Sparse hanging kelp ribbons are present in
the common mesh and painted transparent in Cave/Forest atlases, so only Sea
shows them. This keeps the exception small and texture-led.

Stock newborn/hatchling/young stages use Early; adult/mature use Mature;
ancient/elder use Late. Unknown addon stages safely use Mature until assigned
their own art tier.

## Generator and assets

`scripts/build_dracolich_age_skins.py` regenerates the common mesh marker,
mesh UVs, and all nine diffuse plus nine glow atlases. It imports the existing
original geometry authoring script and converts cube rotations to GeckoLib's
`Rz(-z) Ry(y) Rx(-x)` convention. All art is painted per face into original
UV rectangles; no Dragon Survival texture or mesh is copied.

## Client acceptance still needed

This change adds source/assets but has not had a disposable-client render pass.
Review all 15 species/body combinations, especially the alternative small
wing/flipper attachments, plus three age tiers, Sea kelp visibility, animation,
emissive pass, armor and ordinary-dragon fallback. Model IDs and body
animations are supplied by the native mod. If a native body uses different
visibility rules than expected, adjust the shared attachment mesh per body
before calling the matrix client-accepted.
