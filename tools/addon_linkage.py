"""Compare native addon constant-pool member linkage against exact provider JARs.

Offline JVM class-file declarations and symbolic references only. Reports newly
unresolved links previously resolvable in the old pair, including inherited
members. External ancestors, access/verification, dynamic linkage, and gameplay
are not certified by this bounded comparison. No provider code executes.
"""
import io
import struct
import zipfile

def parse(data):
    f=io.BytesIO(data)
    def read(n):
        b=f.read(n)
        if len(b)!=n:
            raise ValueError("truncated classfile")
        return b
    def u1(): return read(1)[0]
    def u2(): return struct.unpack(">H",read(2))[0]
    def u4(): return struct.unpack(">I",read(4))[0]
    if u4()!=0xcafebabe:
        raise ValueError("invalid classfile magic")
    read(4)
    n=u2()
    cp=[None]*n
    i=1
    while i<n:
        tag=u1()
        if tag==1:
            cp[i]=(tag,read(u2()).decode("utf-8","replace"))
        elif tag in (3,4,5,6):
            read(8 if tag in (5,6) else 4)
            if tag in (5,6): i+=1
        elif tag in (7,8,16,19,20):
            cp[i]=(tag,u2())
        elif tag in (9,10,11,12,17,18):
            cp[i]=(tag,u2(),u2())
        elif tag==15:
            cp[i]=(tag,u1(),u2())
        else:
            raise ValueError("unsupported constant pool tag "+str(tag))
        i+=1
    def utf(i): return cp[i][1]
    def cls(i): return utf(cp[i][1]) if i else None
    u2()
    name=cls(u2())
    parent=cls(u2())
    parents=[parent] if parent else []
    parents += [cls(u2()) for _ in range(u2())]
    members=set()
    for kind in ("field","method"):
        for _ in range(u2()):
            flags=u2()
            ident,desc=utf(u2()),utf(u2())
            members.add((kind,ident,desc))
            for _ in range(u2()):
                u2()
                read(u4())
    refs=set()
    for entry in cp:
        if entry and entry[0] in (9,10,11):
            tag,owner,nt=entry
            refs.add(("field" if tag==9 else "method",cls(owner),utf(cp[nt][1]),utf(cp[nt][2])))
    return name,(parents,members,refs)

def inventory(jar):
    result={}
    with zipfile.ZipFile(jar) as z:
        for name in z.namelist():
            if name.endswith(".class") and not name.startswith("META-INF/"):
                key,entry=parse(z.read(name))
                if key in result:
                    raise ValueError("duplicate class "+key)
                result[key]=entry
    return result

def resolve(graph,owner,key,seen=None):
    if seen is None: seen=set()
    if owner in seen or owner not in graph: return False
    seen.add(owner)
    parents,members,_=graph[owner]
    if key in members: return True
    if key[1] in ("<init>","<clinit>"): return False
    return any(resolve(graph,p,key,seen) for p in parents)

def desc_types(desc):
    import re
    return set(re.findall(r"L([^;]+);",desc))

def compare_linkage(addon,old,new,prefix):
    a,b,c=inventory(addon),inventory(old),inventory(new)
    before={**b,**a}
    after={**c,**a}
    checked=0
    holds=set()
    unknown=0
    for source,(_,_,refs) in sorted(a.items()):
        for kind,owner,name,desc in sorted(refs):
            key=(kind,name,desc)
            if not(owner.startswith(prefix) or owner in a):
                continue
            # Direct provider refs and inherited addon calls that resolved with
            # the old provider. Unknown external links are not regressions.
            if not resolve(before,owner,key):
                if owner.startswith(prefix): unknown+=1
                continue
            checked+=1
            missing=[t for t in desc_types(desc) if t.startswith(prefix) and t in b and t not in c]
            if not resolve(after,owner,key) or missing:
                holds.add((source,kind,owner,name,desc,tuple(sorted(missing))))
    for item in sorted(holds):
        print("ADDON_LINKAGE_HOLD",*item,flush=True)
    print("ADDON_LINKAGE_SUMMARY",prefix,"old-resolved",checked,"newly-unresolved",len(holds),
          "old-unresolved-direct",unknown,flush=True)
    return holds
