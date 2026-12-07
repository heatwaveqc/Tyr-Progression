#!/usr/bin/env python3
"""Compiled Mixin injector census and exact target-method staticness gate (#65).

Reads actual classfile access flags and annotations, including compiler-expanded
constants and selector arrays. Does not load or execute provider classes.
This is a necessary binary precondition, not proof of Mixin weaving/gameplay.
"""
import argparse
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
import hashlib
import io
import json
from pathlib import Path
import struct
import tempfile
import tomllib
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
STATIC = 0x0008
INTERFACE = 0x0200
INJECTORS = {"Inject", "Redirect", "WrapOperation", "ModifyExpressionValue",
             "ModifyArg", "ModifyArgs", "ModifyVariable", "ModifyConstant",
             "WrapWithCondition", "WrapMethod"}
MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;"
NATIVE_ROOTS = ("net/minecraft/", "net/neoforged/neoforge/")

def parse(data):
    f = io.BytesIO(data)
    def read(n):
        out = f.read(n)
        if len(out) != n:
            raise ValueError("truncated classfile")
        return out
    def u1(): return read(1)[0]
    def u2(): return struct.unpack(">H", read(2))[0]
    def u4(): return struct.unpack(">I", read(4))[0]
    if u4() != 0xcafebabe:
        raise ValueError("bad classfile magic")
    read(4)
    cp = [None] * u2()
    i = 1
    while i < len(cp):
        tag = u1()
        if tag == 1: cp[i] = read(u2()).decode("utf-8", "replace")
        elif tag in (3, 4): cp[i] = u4()
        elif tag in (5, 6): cp[i] = read(8); i += 1
        elif tag in (7, 8, 16, 19, 20): cp[i] = u2()
        elif tag in (9, 10, 11, 12, 17, 18): read(4)
        elif tag == 15: read(3)
        else: raise ValueError("unknown constant-pool tag " + str(tag))
        i += 1
    def value():
        tag = chr(u1())
        if tag in "BCDFIJSZsc": return cp[u2()]
        if tag == "e": return (cp[u2()], cp[u2()])
        if tag == "@": return annotation()
        if tag == "[": return [value() for _ in range(u2())]
        raise ValueError("unknown annotation value " + tag)
    def annotation():
        kind = cp[u2()]
        return kind, {cp[u2()]: value() for _ in range(u2())}
    def attrs():
        result = []
        for _ in range(u2()):
            name, size = cp[u2()], u4()
            end = f.tell() + size
            if name in ("RuntimeVisibleAnnotations", "RuntimeInvisibleAnnotations"):
                result.extend(annotation() for _ in range(u2()))
                if f.tell() != end: raise ValueError("invalid annotation size")
            else: read(size)
        return result
    flags, name, parent = u2(), cp[u2()], u2()
    read(2 * u2())
    fields, methods = [], []
    for members in (fields, methods):
        for _ in range(u2()):
            access, member, desc = u2(), cp[u2()], cp[u2()]
            members.append((access, member, desc, attrs()))
    return cp[name], flags, fields, methods, attrs()

def hooks(module):
    with zipfile.ZipFile(module) as z:
        configs = [x["config"] for x in tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())["mixins"]]
        if not configs or len(set(configs)) != len(configs):
            raise ValueError("empty or duplicate mixin config census")
        seen = set()
        for filename in configs:
            config = json.loads(z.read(filename))
            for side in ("mixins", "client", "server"):
                for mixin in config.get(side, []):
                    name = (config["package"] + "." + mixin).replace(".", "/")
                    if name in seen: raise ValueError("duplicate registered mixin " + name)
                    seen.add(name)
                    identity, flags, fields, methods, anns = parse(z.read(name + ".class"))
                    if identity != name: raise ValueError("wrong compiled mixin identity " + name)
                    target, = [v for t,v in anns if t == MIXIN]
                    owners = [s.replace(".", "/") for s in target.get("targets", [])]
                    owners.extend(s[1:-1] for s in target.get("value", []))
                    if not owners: raise ValueError("missing target " + name)
                    if flags & INTERFACE and any(
                        not any(a == "Lorg/spongepowered/asm/mixin/Shadow;" for a,_ in annotations)
                        for _,_,_,annotations in fields):
                        raise ValueError("non-shadow interface mixin field: " + name)
                    for access, member, desc, annotations in methods:
                        for annotation, values in annotations:
                            kind = annotation.rsplit("/", 1)[-1].rstrip(";")
                            if kind not in INJECTORS:
                                if "method" in values and annotation.startswith(("Lorg/spongepowered/asm/mixin/", "Lcom/llamalad7/mixinextras/")):
                                    raise ValueError("unsupported injector: " + name + " " + annotation)
                                continue
                            selectors = values.get("method", [])
                            if not selectors or not isinstance(selectors, list):
                                raise ValueError("unsupported method selector: " + name + "::" + member)
                            for owner in owners:
                                for sel in selectors:
                                    yield (name, side, owner, member, desc, kind, bool(access & STATIC), sel)

def matching(methods, selector):
    if "(" in selector:
        name, desc = selector.split("(", 1)
        return [(flags,n,d) for flags,n,d,_ in methods if n == name and d == "("+desc]
    return [(flags,n,d) for flags,n,d,_ in methods if n == selector]

def mismatch(row, target):
    flags, name, desc = target
    # Non-static handler in a static enclosing method has no mixin instance.
    # Do NOT inspect the invocation being wrapped in place of the enclosing method.
    if flags & STATIC and not row[6]:
        return "non-static callback targets static method"
    # Reverse staticness constraints depend on injector kind and location;
    # this gate deliberately does not assert equivalence for all kinds.
    return None

def audit(module, jars, *, native_classpath=(), require_complete=False, historical=()):
    census = list(hooks(module))
    if not census or len(set(census)) != len(census):
        raise ValueError("empty/duplicate compiled injector census")
    covered, unresolved, failures = set(), [], []
    evaluations = 0
    def inspect(jar, scope, *, history=False):
        nonlocal evaluations
        with zipfile.ZipFile(jar) as z:
            names = set(z.namelist())
            cache = {}
            for row in census:
                name, side, owner, member, desc, kind, is_static, sel = row
                if not scope(owner) or owner+".class" not in names: continue
                if owner not in cache: cache[owner] = parse(z.read(owner+".class"))[3]
                matches = matching(cache[owner], sel)
                if not matches:
                    unresolved.append((jar.name, row, "missing/unsupported selector"))
                    continue
                if not history: covered.add(row)
                evaluations += 1
                for target in matches:
                    reason = mismatch(row, target)
                    if reason: failures.append((jar.name, row, target[2], reason))
    for jar in jars:
        inspect(jar, lambda owner: not owner.startswith(NATIVE_ROOTS))
    for jar in native_classpath:
        inspect(jar, lambda owner: owner.startswith(NATIVE_ROOTS))
    for jar in historical:
        inspect(jar, lambda owner: owner.startswith(("dev/sterner/witchery/", "dev/sterner/witchery_forbidden_magic/")), history=True)
    missing = sorted(set(census)-covered)
    print("COMPILED_MIXIN_CENSUS", len(census), "covered", len(covered),
          "evaluations", evaluations, "unresolved", len(unresolved), "mismatches", len(failures),
          "unverified", len(missing), flush=True)
    for item in failures: print("STATIC_MISMATCH", item, flush=True)
    for item in unresolved: print("UNRESOLVED", item, flush=True)
    for item in missing: print("UNVERIFIED", item, flush=True)
    if failures or unresolved or (require_complete and missing):
        raise ValueError(f"compiled mixin audit holds: mismatch={len(failures)}, unresolved={len(unresolved)}, unverified={len(missing)}")
    return {"census":len(census), "covered":len(covered), "evaluations":evaluations, "unverified":len(missing)}

def verify_digest(path, pin):
    with path.open("rb") as f:
        return hashlib.file_digest(f, pin["algorithm"]).hexdigest() == pin["digest"]

def acquire(pin, cache, prepared):
    filename = pin["filename"]
    if Path(filename).name != filename or not filename.endswith(".jar"):
        raise ValueError("invalid pinned archive filename")
    if pin["algorithm"] not in ("sha1", "sha256", "sha512"):
        raise ValueError("invalid pinned hash algorithm")
    for candidate in prepared:
        if candidate.is_file() and candidate.name == filename and verify_digest(candidate, pin):
            return candidate
    dest = cache / filename
    request = urllib.request.Request(pin["url"], headers={"User-Agent":"Tyr-Progression-compiled-mixin-audit/1.0"})
    with urllib.request.urlopen(request, timeout=120) as stream, dest.open("wb") as out:
        size = 0
        while block := stream.read(1024*1024):
            size += len(block)
            if size > 250_000_000: raise ValueError("provider archive size limit " + filename)
            out.write(block)
    if not verify_digest(dest, pin) or not zipfile.is_zipfile(dest):
        raise ValueError("provider digest/JAR mismatch " + filename)
    return dest

def verify(module, build, classpath):
    locks = sorted((ROOT / "dependencies/mixin-staticness-pins").glob("*.json"))
    if not locks:
        raise ValueError("missing exact compiled-mixin provider lock")
    pins = [p for lock in locks for p in json.loads(lock.read_text())["providers"]]
    if len({p["filename"] for p in pins}) != len(pins):
        raise ValueError("duplicate provider archive pin")
    if not classpath: raise ValueError("missing verified Minecraft/NeoForge compile classpath")
    prepared = list((build / "verified-module-inputs").rglob("*.jar")) + list(classpath)
    # Scratch downloads never enter product resources or published artifacts.
    with tempfile.TemporaryDirectory() as tmp:
        cache = Path(tmp)
        with ThreadPoolExecutor(max_workers=4) as pool:
            paths = list(pool.map(lambda p: acquire(p, cache, prepared), pins))
        current = [p for p, pin in zip(paths,pins) if not pin.get("historical")]
        historical = [p for p, pin in zip(paths,pins) if pin.get("historical")]
        result = audit(module, current, native_classpath=classpath,
                       require_complete=True, historical=historical)
        print("PASS compiled callback staticness", result, flush=True)

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("module", type=Path)
    parser.add_argument("providers", type=Path, nargs="+")
    parser.add_argument("--require-complete", action="store_true")
    args = parser.parse_args()
    audit(args.module, args.providers, require_complete=args.require_complete)
