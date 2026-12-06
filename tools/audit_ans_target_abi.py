#!/usr/bin/env python3
"""Read-only candidate audit for the ANS/Ars/Iron dependency group.

Candidate SHA256 is independently recorded by owner-uploaded Drive metadata.
Baseline hashes are exact TMM Packwiz locks at 3b624a85. No JAR is executed,
bundled, installed or uploaded. Signature parity is not behavioral acceptance.
"""
import difflib
import hashlib
from pathlib import Path
import re
import tempfile
import urllib.request
import zipfile

from audit_jawr_target_abi import ROOT, classes, javap
from audit_mixin_anchors import report

MR = "https://cdn.modrinth.com/data/"
CF = "https://edge.forgecdn.net/files/"
PINS = {
    "ans": (
        ("com.otectus.arsnspells.", MR+"NlMT8pQt/versions/5OeZngO7/ars_n_spells-3.3.5.jar",
         "sha512", "21f27911378853800129de4123b406a1b7dff2993a986f3c944761f059becac55509925f77b8f8ce49502dfc6747b397407454c85b9a339f6c003891d13400e2"),
        ("com.otectus.arsnspells.", CF+"9847/936/ars_n_spells-3.4.3.jar",
         "sha256", "872c33575f3be24846c5a8f731f0bb79bcbdd39be4a43dce93e32953bb1192c4"),
    ),
    "ars": (
        ("com.hollingsworth.arsnouveau.", CF+"9521/184/ars_nouveau-1.21.1-5.13.5.jar",
         "sha1", "cdc946c63e1eb676f0e29e4640335c0ce68d7de3"),
        ("com.hollingsworth.arsnouveau.", CF+"9924/713/ars_nouveau-1.21.1-5.14.0.jar",
         "sha256", "24cb2ec429f830428fb7d133c6240605431d3ea6dfa0a0e5dc513a0f52b22092"),
    ),
    "iron": (
        ("io.redspace.ironsspellbooks.", MR+"s4OWxYQQ/versions/slKLosTb/irons_spellbooks-1.21.1-3.16.3.jar",
         "sha512", "fd782f98c6c59b193c4832f33775291d2a7e639e1e23dd47510bfb494d99d182bec1253566b9394f96c733a0d0108be34bd729614b82dc29e55e096fdeb96f5b"),
        ("io.redspace.ironsspellbooks.", MR+"s4OWxYQQ/versions/Gzh2DpBL/irons_spellbooks-1.21.1-3.16.4.jar",
         "sha256", "c4db1ace9dc8b7440e53186c1f481d967af23a936abbcca372f6317cd354f9fd"),
    ),
    "ironlib": (
        ("io.redspace.", MR+"9nfaJPtX/versions/dgH7P81J/irons_lib-1.21.1-2.3.0.jar",
         "sha512", "74c609a583af1547c36ad39a7f89074a221f106fad5a246810d4921f91d0fc2df5660ef75f47f33e5f546cc51147d78ecbcff883da4a53f24002311697d0a99b"),
        ("io.redspace.", MR+"9nfaJPtX/versions/26w23ufT/irons_lib-1.21.1-2.4.0.jar",
         "sha256", "bb283384114f1f872b982b2abceed073e69eb345451af2b14a966a532662a3cd"),
    ),
}
REF = re.compile(r"(?:com[./]otectus[./]arsnspells|com[./]hollingsworth[./]arsnouveau|io[./]redspace)(?:[./][A-Za-z_$][A-Za-z0-9_$]*)+")
# Include all contract and bridge types, even where Java constructs the class name.
ANS_PACKAGES = ("com.otectus.arsnspells.contract.", "com.otectus.arsnspells.bridge.",
                "com.otectus.arsnspells.casting.")
CP = re.compile(r"#\d+(?=\s+//)")
RELEVANT = re.compile(r"quote|payment|commit|debit|cost|mana|cast|reservoir|sync|route|cooldown|resolve", re.I)

def fetch(pin, path):
    _, url, algo, expected = pin
    req = urllib.request.Request(url, headers={"User-Agent": "Tyr-Progression-static-ABI/1.0"})
    with urllib.request.urlopen(req, timeout=90) as response:
        data = response.read(80_000_001)
    if len(data) > 80_000_000 or hashlib.new(algo, data).hexdigest() != expected:
        raise ValueError("hash/size mismatch: " + url)
    path.write_bytes(data)
    with zipfile.ZipFile(path) as z:
        for name in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
            if name in z.namelist():
                print("NATIVE_METADATA", path.name, z.read(name).decode("utf-8"), flush=True)
                break
        else:
            raise ValueError("no native mod metadata: " + url)
    print("VERIFIED_ANS_GROUP", path.name, algo, expected,
          "sha256", hashlib.sha256(data).hexdigest(), flush=True)

def relevant_code(lines):
    method, keep = "", False
    result = []
    for line in lines:
        if line.startswith("  ") and not line.startswith("    ") and line.rstrip().endswith(";"):
            method = line.strip()
            keep = bool(RELEVANT.search(method))
        if keep and (line.strip().startswith("descriptor:") or "// Method " in line
                     or "// InterfaceMethod " in line or "// Field " in line):
            # Ignore constant pool numbering and instruction offsets only.
            result.append(method + " | " + re.sub(r"^\s*\d+:\s*", "", CP.sub("#", line.strip())))
    return result


# Exact injection anchors: one native quote constructor per managed site.
QUOTE_CALLS = {
    "ArsCastPayments": ("quoteEvent", "QuoteService.quote:(Lnet/minecraft/world/entity/player/Player;Lcom/otectus/arsnspells/contract/ResourceUnit;DLcom/otectus/arsnspells/contract/CostRules;Lcom/otectus/arsnspells/contract/CarrierPolicy;)Lcom/otectus/arsnspells/contract/CostQuote;"),
    "IronsCastPayments": ("quote", "StandardQuotePolicy.quote:(Lcom/otectus/arsnspells/contract/ResourceAmount;Lcom/otectus/arsnspells/contract/CostRules;Lcom/otectus/arsnspells/contract/CarrierPolicy;DD)Lcom/otectus/arsnspells/contract/CostQuote;"),
}
FOCUS = {
    "ArsCastPayments": ("quoteEvent", "commit", "prepare"),
    "IronsCastPayments": ("quote", "price"),
    "IronsCastLifecycle": ("finishEffect", "startEffect", "commitTraining", "stageTraining"),
    "IronsBridge": ("transactionDebit", "subtractExactly", "transactionMana", "transactionMax"),
    "BridgeManager": ("getRoutingSnapshot", "getNativeBridge"),
    "ResourceAccess": ("expectedAfterDebit", "acceptsDebit"),
    "ManaUtil": ("calcMaxMana",),
}

def method_sections(lines):
    sections = {}
    current = None
    for line in lines:
        if line.startswith("  ") and not line.startswith("   "):
            match = re.search(r"([\w$]+)\(", line)
            current = match.group(1) if match else None
            if current:
                sections.setdefault(current, []).append([])
        if current:
            sections[current][-1].append(line)
    return sections

def focused(jar, clazz, side):
    name = clazz.rsplit(".", 1)[-1]
    if name not in FOCUS:
        return
    sections = method_sections(javap(jar, clazz, code=True))
    for method in FOCUS[name]:
        bodies = sections.get(method, [])
        print("FOCUSED_NATIVE", side, clazz, method, "overloads", len(bodies), flush=True)
        for body in bodies:
            print("\n".join(body), flush=True)
    checks = []
    if name in QUOTE_CALLS:
        checks.append(QUOTE_CALLS[name])
    if name == "IronsCastPayments":
        checks.append(("price", QUOTE_CALLS[name][1]))
    for method, target in checks:
        bodies = sections.get(method, [])
        matches = sum(target in line for body in bodies for line in body)
        if matches != 1 or len(bodies) != 1:
            raise ValueError(f"{side} {clazz}.{method} expected unique quote invocation, got {matches} in {len(bodies)} methods")
        print("PASS_NATIVE_QUOTE_ANCHOR", side, clazz, method, matches, flush=True)
    if name == "ManaUtil":
        bodies = sections.get("calcMaxMana", [])
        call = "AttributeInstance.getValue:()D"
        if len(bodies) != 1 or sum(call in line for body in bodies for line in body) != 1:
            raise ValueError(f"{side} {clazz}: personal capacity anchor changed")
        for token in ("MAX_MANA_MODIFIER", "AttributeModifier$Operation.ADD_VALUE", "MaxManaCalcEvent"):
            if not any(token in line for line in bodies[0]):
                raise ValueError(f"{side} {clazz}: capacity semantics require review: {token}")
        print("PASS_NATIVE_ARS_CAPACITY_ANCHOR", side, clazz, flush=True)
    if name in ("ArsCastPayments", "IronsCastLifecycle"):
        method = "commit" if name == "ArsCastPayments" else "finishEffect"
        if len(sections.get(method, [])) != 1:
            raise ValueError(f"{side} {clazz}.{method}: missing or ambiguous receipt seam")
        print("PASS_NATIVE_RECEIPT_ANCHOR", side, clazz, method, flush=True)


def main():
    from focused_native_review import methods
    refs = set()
    for path in (ROOT / "src/main/java").rglob("*.java"):
        refs.update(x.replace("/", ".") for x in REF.findall(path.read_text(encoding="utf-8")))
    with tempfile.TemporaryDirectory() as tmp:
        for provider, (base, target) in PINS.items():
            old, new = (Path(tmp) / (provider + suffix + ".jar") for suffix in ("-old", "-new"))
            fetch(base, old)
            fetch(target, new)
            before, after = classes(old), classes(new)
            selected = {c for c in before | after
                        if c.startswith(base[0]) and
                        (any(r == c or r.startswith(c+".") or c.startswith(r+"$") for r in refs)
                         or provider == "ans" and c.startswith(ANS_PACKAGES))}
            print("ANS_GROUP_CENSUS", provider, len(selected), flush=True)
            if provider in ("ars", "iron"):
                report(old, new, base[0])
            if provider=="ars":
                selected.update({"com.hollingsworth.arsnouveau.api.spell.AbstractSpellPart",
                                 "com.hollingsworth.arsnouveau.api.spell.SpellContext",
                                 "com.hollingsworth.arsnouveau.common.entity.EnchantedFallingBlock"})
            if provider != "ironlib" and not selected:
                raise ValueError("empty native class census: " + provider)
            for clazz in sorted(selected):
                if clazz not in before or clazz not in after:
                    print("ANS_CLASS_CHANGED", clazz, "old", clazz in before, "new", clazz in after, flush=True)
                    continue
                if provider=="ars":
                    with zipfile.ZipFile(old) as z1, zipfile.ZipFile(new) as z2:
                        member=clazz.replace(".","/")+".class"
                        print("ARS_CLASS_BYTES",clazz,"same" if z1.read(member)==z2.read(member) else "changed",flush=True)
                if provider=="ars" and clazz.startswith("com.hollingsworth.arsnouveau.common.spell.effect."):
                    methods(old,new,clazz,{"onResolve","onResolveEntity","onResolveBlock","damage","spawnFangs","spawnCinders","spawnFireworkOnEntity","spawnFireworkOnBlock"} & {m for m,_,_ in __import__("audit_mixin_anchors").sections(javap(old,clazz,code=True),clazz)})
                focused(old, clazz, 'baseline')
                focused(new, clazz, 'candidate')
                a, b = javap(old, clazz), javap(new, clazz)
                print("ANS_CLASS_ABI", clazz, "same" if a == b else "changed", flush=True)
                if a != b:
                    print("\n".join(difflib.unified_diff(a,b,fromfile="old",tofile="candidate",lineterm="")), flush=True)
                x, y = (relevant_code(javap(jar, clazz, code=True)) for jar in (old,new))
                if x != y:
                    diff = list(difflib.unified_diff(x,y,fromfile="old",tofile="candidate",lineterm=""))
                    print("ANS_CALLSITE_CHANGED", clazz, len(diff), "\n"+"\n".join(diff[:160]), flush=True)
                    if len(diff)>160:
                        print("ANS_CALLSITE_DIFF_TRUNCATED", clazz, flush=True)
    print("ANS_GROUP_REPORT_COMPLETE; behavioral review remains required", flush=True)

if __name__ == "__main__":
    main()
