"""Registration-driven native injection census (no class loading or game launch).

The historical parity audit is deliberately retained. This independent census
checks every registered provider-targeting declaration against the current
pinned JAR, including literal arrays and local string constants that the old
scanner skipped. Unknown syntax fails closed within the audited provider scope.
"""
from collections import Counter
from dataclasses import dataclass
import json
from pathlib import Path
import re
import tomllib

INJECTORS = frozenset({
    "Inject", "Redirect", "WrapOperation", "ModifyExpressionValue", "ModifyArg",
    "ModifyArgs", "ModifyVariable", "ModifyConstant", "WrapWithCondition", "WrapMethod",
})
# Annotations that describe an injector or an ordinary mixin declaration, not
# additional executable injection sites. Accessor/Invoker are intentionally
# not exempt: a provider using them requires an explicit audit implementation.
NON_INJECTORS = frozenset({
    "Mixin", "Pseudo", "Shadow", "Unique", "Final", "Mutable", "Dynamic",
    "At", "Slice", "Coerce", "Local", "Share", "Cancellable", "Surrogate",
    "Override", "SuppressWarnings", "Deprecated", "Nullable", "NotNull",
    "NonNull", "SafeVarargs", "Intrinsic",
})
TOKEN = re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'', re.S)
ANNOTATION = re.compile(r'@\s*([\w.]+)\b')
STRING = re.compile(r'"(?:\\.|[^"\\])*"')


def blank(text):
    return "".join("\n" if c == "\n" else " " for c in text)


def without_comments(source):
    return TOKEN.sub(lambda m: blank(m[0]) if m[0].startswith(("//", "/*")) else m[0], source)


def mask(source):
    return TOKEN.sub(lambda m: blank(m[0]), source)


def closing(masked, start):
    pairs = {"(": ")", "{": "}", "[": "]"}
    stack = []
    for i in range(start, len(masked)):
        c = masked[i]
        if c in pairs:
            stack.append(pairs[c])
        elif c in pairs.values():
            if not stack or stack.pop() != c:
                raise ValueError("unbalanced annotation")
            if not stack:
                return i
    raise ValueError("unterminated annotation")


def annotations(source):
    masked = mask(source)
    for m in ANNOTATION.finditer(masked):
        name = m[1].rsplit(".", 1)[-1]
        pos = m.end()
        while pos < len(masked) and masked[pos].isspace():
            pos += 1
        body = ""
        if pos < len(masked) and masked[pos] == "(":
            end = closing(masked, pos)
            body = source[pos + 1:end]
        yield name, m.start(), body


def split_fields(text):
    masked = mask(text)
    result, start, i = [], 0, 0
    while i < len(masked):
        if masked[i] in "({[":
            i = closing(masked, i)
        elif masked[i] == ",":
            result.append(text[start:i].strip())
            start = i + 1
        i += 1
    if text[start:].strip():
        result.append(text[start:].strip())
    return result


def fields(body):
    result = {}
    for part in split_fields(body):
        m = re.match(r"^(\w+)\s*=", part)
        key, value = (m[1], part[m.end():].strip()) if m else ("value", part)
        if key in result:
            raise ValueError("duplicate annotation field: " + key)
        result[key] = value
    return result


def constants(source):
    # Only direct local string constants, never arbitrary Java expressions.
    pattern = r'\bstatic\s+final\s+String\s+(\w+)\s*=\s*("(?:\\.|[^"\\])*")\s*;'
    result = {}
    for m in re.finditer(pattern, source):
        if m[1] in result:
            raise ValueError("duplicate selector constant " + m[1])
        result[m[1]] = json.loads(m[2])
    return result


def strings(expr, values):
    expr = expr.strip()
    parts = split_fields(expr[1:-1]) if expr.startswith("{") and expr.endswith("}") else [expr]
    result = []
    for value in parts:
        if STRING.fullmatch(value):
            result.append(json.loads(value))
        elif value in values:
            result.append(values[value])
        else:
            raise ValueError("unsupported selector expression: " + value[:120])
    if not result or any(not x for x in result) or len(set(result)) != len(result):
        raise ValueError("empty or duplicate selector")
    return result


def integer(expr, default):
    if expr is None:
        return default
    if not re.fullmatch(r"-?\d+", expr):
        raise ValueError("nonliteral injection cardinality: " + expr[:80])
    return int(expr)


def json_unique(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError("duplicate config key: " + key)
        result[key] = value
    return result


def registrations(root):
    java = root / "src/main/java"
    resources = root / "src/main/resources"
    template = root / "src/main/templates/META-INF/neoforge.mods.toml"
    # These are the existing Gradle substitutions, unrelated to mixin tables.
    meta = template.read_text(encoding="utf-8").replace("${mod_id}", "tyr_progression")
    meta = re.sub(r"(?m)^\s*\$\{library_dependency\}\s*$", "", meta)
    configs = [row["config"] for row in tomllib.loads(meta)["mixins"]]
    if not configs or len(set(configs)) != len(configs):
        raise ValueError("empty or duplicate mixin configuration registration")
    registered = {}
    for filename in configs:
        if Path(filename).name != filename or not filename.endswith(".mixins.json"):
            raise ValueError("unsupported mixin config path: " + filename)
        cfg = json.loads((resources / filename).read_text(encoding="utf-8"), object_pairs_hook=json_unique)
        package = cfg["package"]
        plugin = cfg.get("plugin")
        if plugin:
            code = without_comments((java / (plugin.replace(".", "/") + ".java")).read_text(encoding="utf-8"))
            if not re.search(r'\bgetMixins\s*\(\s*\)\s*\{\s*return\s+null\s*;\s*\}', code):
                raise ValueError("dynamic plugin registration needs independent inventory: " + plugin)
        for side in ("mixins", "client", "server"):
            entries = cfg.get(side, [])
            if not isinstance(entries, list):
                raise ValueError("invalid mixin list: " + filename)
            for member in entries:
                qualified = package + "." + member
                path = java / (qualified.replace(".", "/") + ".java")
                if qualified in registered or not path.is_file():
                    raise ValueError("duplicate or missing registered mixin: " + qualified)
                registered[qualified] = (filename, side, path)
    return registered


@dataclass(frozen=True)
class Anchor:
    config: str
    side: str
    mixin: str
    owner: str
    annotation: str
    position: int
    selector: str
    at: str
    target: str | None
    ordinal: int
    require: int
    allow: int


def provider_targets(source, prefix):
    mixins = [(pos, body) for name, pos, body in annotations(source) if name == "Mixin"]
    if not mixins:
        return []
    if len(mixins) != 1:
        raise ValueError("ambiguous @Mixin declaration")
    _, body = mixins[0]
    args = fields(body)
    # Literal target strings and arrays are the current provider contract.
    # If a future typed target or expression could reference this provider,
    # hold instead of silently omitting it.
    if "targets" not in args:
        if prefix in body or prefix in source and re.search(r"\bimport\s+" + re.escape(prefix), source):
            raise ValueError("typed/provider mixin target needs explicit audit support")
        return []
    try:
        owners = strings(args["targets"], constants(source))
    except ValueError:
        if prefix in source:
            raise
        return []
    return [owner for owner in owners if owner.startswith(prefix)]


def declared_anchors(config, side, mixin, source, owners):
    values = constants(source)
    declarations = [(name, pos, body) for name, pos, body in annotations(source) if name not in NON_INJECTORS]
    if not declarations:
        raise ValueError("no auditable injector: " + mixin)
    expected = []
    for name, pos, body in declarations:
        if name not in INJECTORS:
            raise ValueError("unsupported annotation " + mixin + " @" + name)
        args = fields(body)
        selectors = strings(args.get("method", ""), values)
        at_expr = args.get("at")
        at, target, ordinal = "METHOD", None, -1
        if at_expr is not None:
            sites = [(n, b) for n, _, b in annotations(at_expr) if n == "At"]
            if len(sites) != 1:
                raise ValueError("unsupported multiple/absent @At: " + mixin)
            site = fields(sites[0][1])
            at, = strings(site.get("value", ""), values)
            if "target" in site:
                target, = strings(site["target"], values)
            ordinal = integer(site.get("ordinal"), -1)
            if at not in {"HEAD", "RETURN", "TAIL", "INVOKE", "FIELD", "NEW"}:
                raise ValueError("unsupported @At kind " + at + ": " + mixin)
            if at in {"INVOKE", "FIELD", "NEW"} and target is None:
                raise ValueError("missing literal native target: " + mixin)
        elif name != "WrapMethod":
            raise ValueError("unsupported injector without @At: " + mixin)
        for owner in owners:
            for selector in selectors:
                expected.append(Anchor(config, side, mixin, owner, name, pos, selector, at, target,
                                       ordinal, integer(args.get("require"), -1), integer(args.get("allow"), -1)))
    return expected


def inventory(root, prefix):
    registered = registrations(root)
    java = root / "src/main/java"
    # Independent source census: enumerate every provider-targeting @Mixin,
    # not merely the files named in the config or the successfully parsed
    # injectors. A source registration omission therefore cannot pass.
    discovered = {}
    for path in sorted(java.rglob("*.java")):
        source = without_comments(path.read_text(encoding="utf-8"))
        if prefix not in source:
            continue
        try:
            owners = provider_targets(source, prefix)
        except ValueError as exc:
            raise ValueError(str(path.relative_to(java)) + ": " + str(exc)) from exc
        if owners:
            name = ".".join(path.relative_to(java).with_suffix("").parts)
            discovered[name] = (source, owners)
    if not discovered:
        raise ValueError("empty provider source inventory: " + prefix)
    absent = discovered.keys() - registered.keys()
    if absent:
        raise ValueError("unregistered provider mixins: " + ", ".join(sorted(absent)[:8]))
    expected = []
    for name, (source, owners) in sorted(discovered.items()):
        config, side, _ = registered[name]
        expected.extend(declared_anchors(config, side, name, source, owners))
    if not expected or len(set(expected)) != len(expected):
        raise ValueError("empty or duplicate provider injection identities")
    return expected


def reconcile(expected, evaluated):
    want, got = Counter(expected), Counter(evaluated)
    if not want or any(n != 1 for n in want.values()) or want != got:
        missing = list((want - got).elements())
        unexpected = list((got - want).elements())
        raise ValueError(f"native audit coverage mismatch: missing={missing[:3]} unexpected={unexpected[:3]}")


def verify_anchor(anchor, parts, match_selector, count_call):
    matches = match_selector(parts, anchor.selector)
    if len(matches) != 1:
        raise ValueError("missing or ambiguous native method: " + anchor.selector)
    if anchor.target:
        count = count_call(matches, anchor.target, anchor.owner)
        if not count or anchor.ordinal >= count or anchor.ordinal < -1:
            raise ValueError("unresolved native target/ordinal: " + anchor.target)
        effective = 1 if anchor.ordinal >= 0 else count
        if anchor.require > effective or 0 < anchor.allow < effective:
            raise ValueError("native injection cardinality mismatch: " + anchor.target)
    elif anchor.ordinal >= 0:
        raise ValueError("ordinal without a literal target needs explicit audit support")


def report_registered(root, jar, prefix, *, class_inventory, disassemble, sections, match_selector, count_call):
    expected = inventory(root, prefix)
    available = class_inventory(jar)
    cache, evaluated, holds = {}, [], []
    for anchor in expected:
        try:
            if anchor.owner not in available:
                raise ValueError("missing native class")
            if anchor.owner not in cache:
                cache[anchor.owner] = sections(disassemble(jar, anchor.owner, code=True), anchor.owner)
            verify_anchor(anchor, cache[anchor.owner], match_selector, count_call)
        except ValueError as exc:
            holds.append(f"{anchor.mixin} @{anchor.annotation} {anchor.owner}::{anchor.selector}: {exc}")
        evaluated.append(anchor)
    reconcile(expected, evaluated)
    if holds:
        raise ValueError(f"{prefix} registered anchor holds={len(holds)}: " + "; ".join(holds[:8]))
    print("REGISTERED_NATIVE_ANCHORS", prefix, "verified", len(evaluated), "holds", 0, flush=True)
    return len(evaluated)
