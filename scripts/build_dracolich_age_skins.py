#!/usr/bin/env python3
"""Build original shared Dracolich geometry and nine species/age atlases.

The five native Dragon Survival body animation sets share this skeletal mesh.
All art is original TMM material painted into its individual cube-face UVs.
"""
import copy, hashlib, json, math, random
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
import build_dracolich_mesh as author

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT/'compat/progression/src/main/resources/assets/tyr_progression'
SIDES = ['north','south','east','west','up','down']
ATLAS=1024
AGES=('early','mature','late')
SPECIES=('cave','sea','forest')


def convert_geckolib(mesh):
    def Rx(a): c,s=np.cos(a),np.sin(a); return np.array([[1,0,0],[0,c,-s],[0,s,c]])
    def Ry(a): c,s=np.cos(a),np.sin(a); return np.array([[c,0,s],[0,1,0],[-s,0,c]])
    def Rz(a): c,s=np.cos(a),np.sin(a); return np.array([[c,-s,0],[s,c,0],[0,0,1]])
    def P(r): x,y,z=np.radians(r); return Rz(z)@Ry(y)@Rx(x)
    def G(r): x,y,z=np.radians(r); return Rz(-z)@Ry(y)@Rx(-x)
    for cubes in mesh['attachments'].values():
        for cube in cubes:
            if 'rotation' not in cube: continue
            R=P(cube['rotation']); b=-np.arcsin(np.clip(R[2,0],-1,1))
            a=np.arctan2(R[2,1],R[2,2]); g=np.arctan2(R[1,0],R[0,0])
            cube['rotation']=[round(float(v),5) for v in [-a,b,-g]]
    mesh['coordinates']='bedrock_model_space_geckolib_rotation'


def add_seagrass(mesh):
    author.PARTS=mesh['attachments']
    # Hanging ribbons grow sparsely from the rib cage and tail; all species use
    # the geometry, while only Sea atlases paint it opaque.
    strips=[(-4,18,-2.8,2.8,0),(-2.5,16,-2.1,3.8,9),(1.8,17,-2.5,3.1,-8),
            (4,14,-1.5,2.3,6),(-1.8,11,-3.2,4.2,-6),(1.6,8,-2.4,3.5,7),
            (0,5,-1.8,2.9,-5)]
    for x,y,z,length,angle in strips:
        author.bar('Torso',[x,y,z],[x+angle/25,y-length,z-.3],.18,'bone')
        author.PARTS['Torso'][-1]['material']='grass'
    # Side sprigs lie close to the posterior ribs instead of forming a fringe.
    for s in (-1,1):
        for y,z,L in [(16,-1,2.4),(12,-.5,3.3),(8,.5,2.1)]:
            author.bar('Torso',[s*1.2,y,z],[s*2.3,y-L,z-.4],.16,'bone')
            author.PARTS['Torso'][-1]['material']='grass'
    return mesh


def mat_color(species,age,material):
    age_i=AGES.index(age)
    if material=='soul': return (255, (138,104,70)[age_i], (35,42,49)[age_i])
    if material=='grass': return (27,82,68)
    if material in ('magic','effect'): return (0,0,0)
    palettes={
      'cave':{'bone':[(39,37,43),(29,28,32),(47,43,43)],'joint':[(58,39,34),(55,35,30),(72,48,37)],'tooth':[(107,78,62),(91,66,56),(119,94,73)],'horn':[(28,28,34),(21,22,27),(39,37,40)]},
      'sea':{'bone':[(205,211,194),(172,190,180),(139,161,153)],'joint':[(118,151,137),(88,130,124),(69,106,105)],'tooth':[(225,213,177),(192,193,165),(162,174,155)],'horn':[(151,184,171),(102,157,150),(70,125,124)]},
      'forest':{'bone':[(221,217,194),(195,196,166),(161,169,141)],'joint':[(158,153,121),(117,130,91),(85,110,70)],'tooth':[(239,230,204),(207,211,177),(170,190,140)],'horn':[(189,184,154),(142,162,110),(98,132,78)]}}
    return palettes[species][material][age_i]


def paint(w,h,species,age,material,seed,effect=False):
    rng=random.Random(seed); dimg=Image.new('RGBA',(w,h),(0,0,0,0)); gimg=Image.new('RGBA',(w,h),(0,0,0,0))
    if effect or material=='magic':
        d=ImageDraw.Draw(dimg);g=ImageDraw.Draw(gimg)
        color={'cave':(255,105,15,255),'sea':(58,235,223,255),'forest':(171,220,82,255)}[species]
        d.rectangle((1,1,w-2,h-2),outline=color,width=1);g.rectangle((1,1,w-2,h-2),outline=color,width=1)
        for yy in range(5,h-3,13):
            poly=[(w//2,yy),(w-5,yy+4),(w//2,yy+8),(4,yy+4),(w//2,yy)]
            d.line(poly,fill=color,width=2);g.line(poly,fill=color,width=2)
        return dimg,gimg
    if material=='grass' and species!='sea': return dimg,gimg
    base=mat_color(species,age,material)
    for y in range(h):
        for x in range(w):
            edge=min(x,y,w-1-x,h-1-y)
            noise=rng.randrange(-8,9)+(7 if edge==0 else 0)
            # Bone strata and subtle salt/stone speckling.
            strata=(3 if species=='sea' and y%7<2 else 0)
            pix=tuple(max(0,min(255,c+noise+strata)) for c in base)+(255,)
            dimg.putpixel((x,y),pix)
    d=ImageDraw.Draw(dimg);g=ImageDraw.Draw(gimg)
    if material=='grass':
        # Banded dark kelp with a luminous blue-green central edge.
        for yy in range(h):
            for xx in range(w):
                edge=min(xx,w-1-xx); shade=(xx+yy//3)%4
                c=(20+shade*4,76+shade*7,58+shade*5,255)
                dimg.putpixel((xx,yy),c)
        if w>=3: g.line((w//2,0,w//2,h-1),fill=(18,62,36,90),width=1)
        return dimg,gimg
    # Species and age-specific weathering.
    if species=='cave':
        crack_prob={'early':.22,'mature':.47,'late':.68}[age]
        if material in ('bone','joint','horn') and rng.random()<crack_prob and w>2 and h>3:
            x=rng.randrange(w);pts=[]
            for yy in range(0,h,max(1,h//6)):
                x=max(0,min(w-1,x+rng.choice([-1,0,1])));pts.append((x,yy))
            d.line(pts,fill=(175,62,14,255),width=1)
            if age!='early': g.line(pts,fill=(255,84,7,255),width=1)
        if age=='late' and material in ('bone','joint'):
            for _ in range(max(1,(w*h)//65)):
                x,y=rng.randrange(w),rng.randrange(h)
                d.point((x,y),fill=(116,104,97,150))
    elif species=='sea':
        # Fine turquoise patina accumulates in seams, with age-worn salt edges.
        if material in ('bone','joint','horn'):
            for yy in range(h):
                if yy%max(3,h//5 or 1)==0 and rng.random()<(.28+.18*AGES.index(age)):
                    d.line((0,yy,w-1,yy),fill=(53,147,139,130),width=1)
            if age!='early':
                for _ in range((w*h)//55):
                    x,y=rng.randrange(w),rng.randrange(h)
                    d.point((x,y),fill=(48,137,124,150))
        if material=='joint' and rng.random()<.45:
            d.ellipse((0,0,max(1,w//2),max(1,h//2)),fill=(210,109,87,220))
    else:
        # Moss patches grow mainly over bone surfaces and joints as age advances.
        if material in ('bone','joint','horn'):
            count={'early':0,'mature':max(1,w*h//75),'late':max(2,w*h//28)}[age]
            moss=[(93,116,49,220),(124,137,62,220),(57,101,52,200)]
            for _ in range(count):
                x,y=rng.randrange(w),rng.randrange(h)
                r=rng.choice([1,1,2,3]) if w*h>25 else 1
                d.ellipse((x-r,y-r,x+r,y+r),fill=rng.choice(moss))
            if age=='late' and w>4 and h>4:
                d.line((0,h-2,w//3,max(0,h-4)),fill=(75,103,48,210),width=2)
    # Soul core color varies across habitat; glow increases with age slightly.
    if material=='soul':
        for yy in range(h):
            for xx in range(w):
                t=abs(2*xx/max(1,w-1)-1)
                if species=='cave': c=(255,int(192-70*t),int(28-12*t),255)
                elif species=='sea': c=(65,int(250-35*t),int(230-20*t),255)
                else: c=(185,int(245-30*t),int(45-15*t),255)
                dimg.putpixel((xx,yy),c);gimg.putpixel((xx,yy),c)
    return dimg,gimg


def build():
    mesh=add_seagrass(copy.deepcopy(author.author()))
    # Resolve source material by original palette-column metadata.
    old={int(v[0]/16):k for k,v in mesh['materials'].items()}
    entries=[]
    for bone,cubes in mesh['attachments'].items():
        for i,cube in enumerate(cubes):
            material='magic' if bone.startswith('Magic') else cube.get('material',old.get(int(cube['uv']['north']['uv'][0]/16),'bone'))
            # The author bar tags material by a small UV palette x coordinate.
            for side in SIDES:
                x,y,z=cube['size']; ww,hh=(x,y) if side in ('north','south') else (z,y) if side in ('east','west') else (x,z)
                w,h=max(4,min(96,math.ceil(ww*3))),max(4,min(192,math.ceil(hh*3)))
                if bone.startswith('Magic'): w,h=(24,96) if hh>20 else (24,24)
                entries.append((bone,i,side,material,w,h,bone.startswith('Magic')))
    entries.sort(key=lambda e:(-e[5],-e[4],e[0],e[1],e[2]))
    mesh.pop('materials',None);mesh['identifier']='tmm:dracolich_shared_v1';mesh['texture_size']=[ATLAS,ATLAS]
    convert_geckolib(mesh)
    for species in SPECIES:
      for age in AGES:
        diffuse=Image.new('RGBA',(ATLAS,ATLAS),(0,0,0,0));glow=Image.new('RGBA',(ATLAS,ATLAS),(0,0,0,0));x=y=row=1
        for bone,i,side,material,w,h,effect in entries:
            if x+w+2>ATLAS:x=1;y+=row+2;row=1
            if y+h+2>ATLAS:raise RuntimeError(f'atlas overflow for {species}/{age}: {y+h}')
            seed=int.from_bytes(hashlib.sha256(f'{bone}:{i}:{side}:{species}:{age}'.encode()).digest()[:8])
            d,g=paint(w,h,species,age,material,seed,effect)
            diffuse.paste(d,(x,y));glow.paste(g,(x,y))
            mesh['attachments'][bone][i]['uv'][side]={'uv':[x,y],'uv_size':[w,h]}
            x+=w+2;row=max(row,h)
        # Mesh is species-independent; capture UV map only once.
        out=RES/'textures/entity/dracolich';out.mkdir(parents=True,exist_ok=True)
        diffuse.save(out/f'{species}_{age}.png');glow.save(out/f'{species}_{age}_glow.png')
    for cubes in mesh['attachments'].values():
        for cube in cubes: cube.pop('material',None)
    dr=RES/'dracolich';dr.mkdir(parents=True,exist_ok=True)
    (dr/'shared.mesh.json').write_text(json.dumps(mesh,separators=(',',':'))+'\n')
    (RES/'geo').mkdir(parents=True,exist_ok=True)
    (RES/'geo/dracolich_shared.geo.json').write_text(json.dumps({'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.tmm_unassembled_marker','texture_width':ATLAS,'texture_height':ATLAS},'bones':[{'name':'tmm_unassembled_marker','pivot':[0,0,0]}]}]},indent=2)+'\n')
    print(f"shared mesh={sum(map(len,mesh['attachments'].values()))} cubes, face UVs={len(entries)}; generated 9 diffuse + 9 glow atlases")

if __name__=='__main__': build()
