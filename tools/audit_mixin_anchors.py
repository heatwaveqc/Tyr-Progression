"""Diagnostic inventory of literal optional mixin selectors against actual JARs.
Unsupported annotation syntax is reported, not treated as passing. Counts are
static bytecode evidence only: no Mixin application or gameplay is implied.
"""
from pathlib import Path
import re
from audit_jawr_target_abi import ROOT, classes, javap

MIXIN = re.compile(r'@Mixin\s*\(\s*targets\s*=\s*"([^"]+)"')
INJECT = re.compile(r'@(Inject|Redirect|WrapOperation|ModifyExpressionValue|ModifyArg|ModifyArgs|ModifyVariable|ModifyConstant|WrapWithCondition|WrapMethod)\s*\(')
SELECTOR = re.compile(r'\bmethod\s*=\s*"([^"]+)"')
TARGET = re.compile(r'\btarget\s*=\s*"([^"]+)"')

def sections(lines, owner):
    current = None
    result = []
    for line in lines:
        if line.startswith("  ") and not line.startswith("   "):
            match = re.search(r"([\w.$<>]+)\(", line)
            current = [("<init>" if match.group(1)==owner else match.group(1)), "", []] if match else None
            if current:
                result.append(current)
        elif current and line.strip().startswith("descriptor:"):
            current[1] = line.split("descriptor:", 1)[1].strip()
        elif current:
            current[2].append(line)
    return result

def match_selector(parts, selector):
    if "(" in selector:
        name, desc = selector.split("(", 1)
        return [x for x in parts if x[0] == name and x[1] == "(" + desc]
    return [x for x in parts if x[0] == selector]

def count_call(parts, target, owner):
    # Mixin Lowner;member(desc) vs javap // Method owner.member:(desc).
    if not target.startswith("L") or ";" not in target:
        return None
    cls, member = target[1:].split(";", 1)
    if "(" in member:
        name, desc = member.split("(", 1)
        token = name + ":(" + desc
    elif ":" in member:
        token = member
    else:
        return None
    qualified = cls + "." + token
    short = token if cls == owner.replace(".", "/") else None
    lines = [line.split("// ",1)[1] for x in parts for line in x[2] if "// " in line]
    return sum(any(line == kind + item for kind in ("Method ", "InterfaceMethod ", "Field ")
                   for item in (qualified, short) if item is not None)
               for line in lines)

def report(old, new, prefix):
    before, after = classes(old), classes(new)
    cache = {}
    def read(jar, name, inventory):
        if name not in inventory:
            return []
        key = (jar, name)
        if key not in cache:
            cache[key] = sections(javap(jar, name, code=True), name)
        return cache[key]
    checked = holds = 0
    for path in sorted((ROOT / "src/main/java").rglob("*.java")):
        source = path.read_text(encoding="utf-8")
        m = MIXIN.search(source)
        if not m or not m.group(1).startswith(prefix):
            continue
        owner = m.group(1)
        a, b = read(old, owner, before), read(new, owner, after)
        matches = list(INJECT.finditer(source))
        if not matches:
            print("MIXIN_MANUAL_REVIEW", path.name, owner, "no supported literal injector", flush=True)
            continue
        for i, item in enumerate(matches):
            block = source[item.start():matches[i+1].start() if i+1<len(matches) else len(source)]
            selector = SELECTOR.search(block)
            if not selector:
                print("MIXIN_MANUAL_REVIEW", path.name, owner, item.group(1), "nonliteral selector", flush=True)
                continue
            sel = selector.group(1)
            x, y = match_selector(a,sel), match_selector(b,sel)
            targets = TARGET.findall(block)
            counts = [(t,count_call(x,t,owner),count_call(y,t,owner)) for t in targets]
            bad = not x or not y or len(x)!=len(y) or any(p is None or p==0 or p!=q for _,p,q in counts)
            checked += 1
            holds += int(bad)
            print("MIXIN_ANCHOR_HOLD" if bad else "MIXIN_ANCHOR_PARITY", path.name, owner, sel,
                  "methods",len(x),len(y),"targets",counts,flush=True)
            if not targets or item.group(1) in ("ModifyVariable","ModifyConstant","ModifyArg","ModifyArgs"):
                print("MIXIN_MANUAL_REVIEW",path.name,sel,"ordinal/local/return semantics",flush=True)
            if bad:
                for side, parts in (("baseline", x), ("candidate", y)):
                    for part in parts:
                        print("MIXIN_ANCHOR_BODY",side,owner,sel,part[1],"\n"+"\n".join(part[2][:180]),flush=True)
    print("MIXIN_ANCHOR_SUMMARY",prefix,"checked",checked,"holds",holds,flush=True)
    return checked, holds
