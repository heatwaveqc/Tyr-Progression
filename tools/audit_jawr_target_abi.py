#!/usr/bin/env python3
"""Compare exact TMM #1035 Witchery candidate ABI against the installed baseline.
Read-only provider downloads, static javap; no provider code is executed.
A successful report is evidence for review, not compatibility approval.
"""
import difflib
import hashlib
from pathlib import Path
import re
import subprocess
import tempfile
import tomllib
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parents[1]
# Exact SHA256 values from historical audits and TMM run 47465070833.
PINS = {
    "witchery": (
        ("LCO8KZvC", "TWcJbsjg", "witchery-0.5.39%2Bmc1.21.1.jar",
         "81557ceb1b878d2aa8df5fcbcc468b82479d1e38d38097873a6ffb225324e256"),
        ("LCO8KZvC", "CiFDLZF3", "witchery-0.5.42%2Bmc1.21.1.jar",
         "9846513b24196a811e8230226fbbe54e922c480f101e557bee4a66d2f74415db"),
    ),
    "witchery_forbidden_magic": (
        ("pitZv4pV", "YgPMe2M7", "witchery_forbidden_magic-0.5.37%2Bmc1.21.1.jar",
         "e1f8a919946bc7997106fce1163dcfb5e436ae0f4482bbe7f4b0a81d35028fc0"),
        ("pitZv4pV", "CE3XBUXp", "witchery_forbidden_magic-0.5.42%2Bmc1.21.1.jar",
         "171d79df08abd6fd71d14ffd1dc24f851a070492506b2d15825da5297cfbe411"),
    ),
}
REFERENCE = re.compile(r"dev[./]sterner[./]witchery(?:_forbidden_magic)?(?:[./][A-Za-z_$][A-Za-z0-9_$]*)+")
CORE = {
    "dev.sterner.witchery.feature.affliction.vampire.VampireEvents",
    "dev.sterner.witchery.feature.affliction.vampire.VampireLeveling",
    "dev.sterner.witchery.feature.affliction.werewolf.WerewolfLeveling",
    "dev.sterner.witchery_forbidden_magic.feature.affliction.lich.LichdomLeveling",
}

def fetch(pin, dest, *, algorithm="sha256"):
    project, version, name, expected = pin
    url = f"https://cdn.modrinth.com/data/{project}/versions/{version}/{name}"
    req = urllib.request.Request(url, headers={"User-Agent": "Tyr-Progression-static-ABI/1.0"})
    with urllib.request.urlopen(req, timeout=90) as stream:
        data = stream.read(80_000_001)
    if len(data) > 80_000_000 or hashlib.new(algorithm, data).hexdigest() != expected:
        raise ValueError("provider digest or size mismatch: " + name)
    dest.write_bytes(data)
    if not zipfile.is_zipfile(dest):
        raise ValueError("not a JAR: " + name)
    print("VERIFIED", project, version, expected, flush=True)

def classes(jar):
    with zipfile.ZipFile(jar) as z:
        return {x[:-6].replace("/", ".") for x in z.namelist() if x.endswith(".class")}

def javap(jar, clazz, *, code=False):
    args = ["javap", "-classpath", str(jar), "-p", "-s"]
    if code:
        args.append("-c")
    return subprocess.run(args + [clazz], capture_output=True, text=True,
                          check=True, timeout=30).stdout.splitlines()

def referenced_classes():
    refs = set(CORE)
    for p in (ROOT / "src/main/java").rglob("*.java"):
        for ref in REFERENCE.findall(p.read_text(encoding="utf-8")):
            refs.add(ref.replace("/", "."))
    return refs

def native_version(jar, mod):
    with zipfile.ZipFile(jar) as z:
        metadata = tomllib.loads(z.read("META-INF/neoforge.mods.toml").decode())
        version = next(m["version"] for m in metadata["mods"] if m["modId"] == mod)
        if version == "$"+"{file.jarVersion}":
            version = next(line.partition(": ")[2].strip() for line in
                           z.read("META-INF/MANIFEST.MF").decode().splitlines()
                           if line.startswith("Implementation-Version: "))
        print("JAWR_LOADER_VERSION",mod,version,flush=True)
        return version

def native_bytes(jar, clazz):
    with zipfile.ZipFile(jar) as z:
        return z.read(clazz.replace(".","/")+".class")

def normalized(lines):
    return [re.sub(r"#\d+(?=[,\s])", "#", line) for line in lines]

def core_anchor(jar, clazz):
    from audit_mixin_anchors import sections
    bodies = sections(javap(jar,clazz,code=True),clazz)
    if clazz.endswith(".VampireEvents"):
        matches=[x for x in bodies if x[0]=="onItemUseFinish"]
        target="isSolidFood:(Lnet/minecraft/world/item/ItemStack;)Z"
        if len(matches)!=1 or sum(target in line for line in matches[0][2])!=1:
            raise ValueError("native vampire food anchor changed")
    else:
        matches=[x for x in bodies if x[0]=="setLevel" and x[1]=="(Lnet/minecraft/server/level/ServerPlayer;I)V"]
        if len(matches)!=1:
            raise ValueError("native acquisition selector changed: "+clazz)
    print("PASS_JAWR_CORE_ANCHOR",jar.name,clazz,flush=True)


# TMM #1061: exact retained Curios artifact. This focused diagnostic is not
# a runtime Mixin application proof or permission to change a provider gate.
CURIOS_PIN = ("vvuO3ImH", "8lywiRts", "curios-neoforge-9.6.1%2B1.21.1.jar",
              "da2b98fac6c9c01cddbc37e35392f9ba4ef430b580549297bfbff2f04632d31b63da66f5db281e28bc7828f7a0f31672c0a71008ac8f2f530fe43e78ae0c4bc0")

def curios_report(old, new, directory):
    curios = Path(directory) / "curios-9.6.1.jar"
    fetch(CURIOS_PIN, curios, algorithm="sha512")
    if native_version(curios, "curios") not in ("9.6.1", "9.6.1+1.21.1"):
        raise ValueError("unexpected Curios native version")
    for jar in (old, new):
        names = sorted(c for c in classes(jar) if c.endswith(".keep_inv.CuriosMixin"))
        print("CURIOS_MIXIN_CENSUS", jar.name, names, flush=True)
        for name in names:
            verbose = subprocess.run(["javap", "-classpath", str(jar), "-p", "-v", name],
                                     capture_output=True, text=True, check=True, timeout=30).stdout
            # The classfile annotations, not the upstream changelog, disclose
            # the actual mixin target, injector methods, descriptors and anchors.
            lines = [line.strip() for line in verbose.splitlines()
                     if re.match(r"\s+(?:method|target|value|targets|ordinal|require|remap|argsOnly|index)=", line)
                     or re.match(r"\s+(?:org\.spongepowered\.asm\.mixin|com\.llamalad7\.mixinextras)\..*\($", line)]
            print("CURIOS_MIXIN_ANNOTATIONS", jar.name, name, "\n" + "\n".join(lines), flush=True)
    # Enumerate the actual native death-drop methods, including compiler-
    # generated lambdas, without assuming the target owner or lambda suffix.
    with zipfile.ZipFile(curios) as archive:
        owners = sorted(n[:-6].replace("/", ".") for n in archive.namelist()
                        if n.endswith(".class") and b"playerDrops" in archive.read(n))
    for owner in owners:
        lines = javap(curios, owner)
        for i, line in enumerate(lines[:-1]):
            if "playerDrops(" in line or "lambda$playerDrops$" in line or "handleDrops(" in line:
                print("CURIOS_NATIVE_DROP_METHOD", owner, line.strip(), lines[i+1].strip(), flush=True)
    owner = "top.theillusivec4.curios.common.event.CuriosEventHandler"
    lines = javap(curios, owner)
    headers = [(line, lines[i+1].strip().removeprefix("descriptor: "))
               for i, line in enumerate(lines[:-1]) if " handleDrops(" in line]
    if len(headers) != 1:
        raise ValueError("Curios handleDrops selector absent or ambiguous")
    header, desc = headers[0]
    args = desc.partition("(")[2].partition(")")[0]
    types = re.findall(r"\\[*(?:L[^;]+;|[BCDFIJSZ])", args)
    if "".join(types) != args:
        raise ValueError("unparsed Curios handleDrops descriptor: " + desc)
    slot = 0 if " static " in header else 1
    slots = {}
    for arg in types:
        slots[slot] = arg
        slot += 2 if arg in ("J", "D") else 1
    # Exact candidate annotation: ModifyVariable at HEAD, argsOnly index 7;
    # MixinExtras @Local(argsOnly=true) LivingEntity. No generated-lambda dependence.
    if slots.get(7) != "Z" or types.count("Lnet/minecraft/world/entity/LivingEntity;") != 1:
        raise ValueError("Curios handleDrops argument contract changed: " + repr(slots))
    print("PASS_CURIOS_DROP_ARGUMENTS", desc, slots, flush=True)
    print("CURIOS_REPORT_COMPLETE: exact selector/argument check; runtime smoke still required", flush=True)

def main():
    from audit_mixin_anchors import report
    from focused_native_review import methods
    refs = referenced_classes()
    corpus = "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "src/main/java").rglob("*.java")).replace("/", ".")
    with tempfile.TemporaryDirectory() as d:
        for key, pins in PINS.items():
            old, new = (Path(d) / (key + suffix + ".jar") for suffix in ("-old", "-new"))
            fetch(pins[0], old)
            fetch(pins[1], new)
            for jar,release in ((old,"0.5.39" if key=="witchery" else "0.5.37"),(new,"0.5.42")):
                if native_version(jar,key) not in (release,release+"+mc1.21.1"):
                    raise ValueError("unexpected native loader version: "+key)
            before, after = classes(old), classes(new)
            prefix = "dev.sterner." + key + "."
            selected = {c for c in before | after if c.startswith(prefix)
                        and (any(r == c or r.startswith(c + ".") or c.startswith(r+"$") for r in refs)
                             or c[len(prefix):] in corpus)}
            missing_core = {c for c in CORE if c.startswith(prefix)} - selected
            if missing_core:
                raise ValueError("core class absent from both binaries: " + str(sorted(missing_core)))
            print("REFERENCED_CLASSES", key, len(selected), flush=True)
            for clazz in sorted(selected):
                if clazz not in before or clazz not in after:
                    print("CLASS_CHANGED", clazz, "old", clazz in before, "new", clazz in after, flush=True)
                    if clazz in CORE:
                        raise ValueError("core class missing on one side: "+clazz)
                    continue
                identical = native_bytes(old,clazz)==native_bytes(new,clazz)
                print("JAWR_CLASS_BYTES",clazz,"same" if identical else "changed",flush=True)
                a, b = javap(old, clazz), javap(new, clazz)
                if not identical:
                    x,y=(normalized(javap(jar,clazz,code=True)) for jar in (old,new))
                    diff=list(difflib.unified_diff(x,y,fromfile="old",tofile="candidate",lineterm=""))
                    print("JAWR_BYTECODE_DIFF",clazz,len(diff),"\n"+"\n".join(diff[:220]),flush=True)
                    if len(diff)>220:
                        print("JAWR_BYTECODE_DIFF_TRUNCATED",clazz,flush=True)
                print("CLASS_ABI", clazz, "same" if a == b else "changed", flush=True)
                if a != b:
                    print("\n".join(difflib.unified_diff(a, b, fromfile="old", tofile="candidate", lineterm="")), flush=True)
                if clazz in CORE:
                    core_anchor(old,clazz)
                    core_anchor(new,clazz)
                    print("CORE_TARGET_DISASSEMBLY", clazz, "\n" + "\n".join(javap(new, clazz, code=True)), flush=True)
            if key=="witchery":
                curios_report(old, new, d)
                methods(old,new,prefix+"content.block.ritual.GoldenRitualChalkBlockEntity",
                        {"beginRitual","tickCurrentEvent","finishRitual","resetRitual","saveAdditional","loadAdditional"})
            else:
                methods(old,new,prefix+"feature.affliction.lich.LichdomEvents",{"onDeath"})
            report(old,new,prefix)
            unresolved = {r for r in refs if r.startswith(prefix)
                          and not any(r == c or r.startswith(c + ".") for c in selected)}
            for r in sorted(unresolved):
                print("UNRESOLVED_SOURCE_REFERENCE", r, flush=True)
    print("ABI_REPORT_COMPLETE: review all changes before allowing 0.5.42", flush=True)

if __name__ == "__main__":
    main()
