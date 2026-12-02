"""Convert Dracolich mesh cube rotations from the authoring convention Rz(z)Ry(y)Rx(x)
to GeckoLib's Bedrock convention Rz(-z)Ry(y)Rx(-x). Cubes stay in raw (unrotated)
bone space like native cubes, so native rest rotations still pose them.

The generator's bar() solved angles for Rz(z)Ry(y)Rx(x); GeckoLib 4.9.3 bakes
X-mirrored with X/Y negated, i.e. Rz(-z)Ry(y)Rx(-x) in model space, so every
angled bar rendered mirrored. Bone rest rotations are NOT compensated: the mesh
was authored between native raw-space joint pivots, exactly like native cubes.

usage: python scripts/fix_dracolich_mesh_geckolib.py <in.mesh.json> <out.mesh.json>
Run once on an authoring-convention mesh; do not run it twice.
"""
import json, sys, numpy as np
MESH, OUT = sys.argv[1:3]
def Rx(a): c,s=np.cos(a),np.sin(a); return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def Ry(a): c,s=np.cos(a),np.sin(a); return np.array([[c,0,s],[0,1,0],[-s,0,c]])
def Rz(a): c,s=np.cos(a),np.sin(a); return np.array([[c,-s,0],[s,c,0],[0,0,1]])
def P(r): x,y,z=np.radians(r); return Rz(z)@Ry(y)@Rx(x)
def G(r): x,y,z=np.radians(r); return Rz(-z)@Ry(y)@Rx(-x)
mesh=json.load(open(MESH)); worst=0; n=0
for cubes in mesh['attachments'].values():
    for c in cubes:
        if 'rotation' not in c: continue
        R=P(c['rotation'])
        b=-np.arcsin(np.clip(R[2,0],-1,1)); a=np.arctan2(R[2,1],R[2,2]); g=np.arctan2(R[1,0],R[0,0])
        e=np.degrees([-a,b,-g]); e[np.abs(e)<1e-9]=0
        c['rotation']=[round(float(v),5) for v in e]; n+=1
        worst=max(worst,np.abs(G(c['rotation'])-R).max())
mesh['coordinates']='bedrock_model_space_geckolib_rotation'
open(OUT,'w',newline='\n').write(json.dumps(mesh,separators=(',',':'))+'\n')
print(f'converted {n} rotated cubes; max matrix error {worst:.1e}')
