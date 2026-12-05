"""Focused review of changed native methods; do not bury a death seam in a class-wide diff."""
import difflib
import re
from audit_jawr_target_abi import javap
from audit_mixin_anchors import sections

def methods(old,new,clazz,names):
    def read(jar):
        return {(m,d):[re.sub(r"#\d+(?=[,\s])","#",x).rstrip() for x in lines]
                for m,d,lines in sections(javap(jar,clazz,code=True),clazz) if m in names}
    a,b=read(old),read(new)
    for key in sorted(a.keys()|b.keys()):
        diff=list(difflib.unified_diff(a.get(key,[]),b.get(key,[]),lineterm=""))
        print("FOCUSED_METHOD_REVIEW",clazz,key,"same" if not diff else "changed",len(diff),flush=True)
        if diff:
            print("\n".join(diff),flush=True)
    for name in names:
        if not any(k[0]==name for k in a.keys()&b.keys()):
            print("FOCUSED_METHOD_HOLD",clazz,name,flush=True)
