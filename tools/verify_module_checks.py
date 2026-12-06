#!/usr/bin/env python3
"""Preserve the exact product checks in the Gradle check contract, for CI and release."""
from pathlib import Path
import json
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]

def bounded_tail(path, limit=6144):
    """Read only the end of a diagnostic file, never the whole file."""
    with path.open("rb") as stream:
        size = stream.seek(0, 2)
        stream.seek(max(0, size - limit))
        raw = stream.read(limit)
    decoded = raw.decode("utf-8", errors="replace")
    safe = "".join(c if c.isprintable() or c in "\n\t" else "?" for c in decoded)
    # Bound encoded output, including prefixes, and prevent workflow commands.
    excerpt = "\n".join("| " + line for line in safe.split("\n"))
    return "| " + excerpt.encode("utf-8")[-6144:].decode("utf-8", errors="ignore")


def run_checks(commands, output_dir, cwd=ROOT):
    output_dir.mkdir(parents=True, exist_ok=True)
    summary = output_dir / "summary.json"
    records = []
    def write_summary():
        summary.write_text(json.dumps(records, indent=2) + "\n", encoding="utf-8")

    # Remove only this runner's known generated files from previous local runs.
    for name, _ in commands:
        (output_dir / (name + ".log")).unlink(missing_ok=True)
    write_summary()
    for name, command in commands:
        log = output_dir / (name + ".log")
        with log.open("wb") as stream:
            result = subprocess.run(command, cwd=cwd, stdout=stream,
                                    stderr=subprocess.STDOUT, check=False)
        record = {"check": name, "exit": result.returncode,
                  "bytes": log.stat().st_size, "log": log.name}
        records.append(record)
        write_summary()
        print(f"{name}: exit={result.returncode}; diagnostic bytes={record['bytes']}; file={log.name}", flush=True)
        if result.returncode:
            print("Bounded failure excerpt (tail; may be truncated):", flush=True)
            print(bounded_tail(log), flush=True)
            result.check_returncode()


def static(inputs):
    commands = [
        ("bounded-diagnostics-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_verify_module_checks.py"]),
        ("library-artifact-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_library_artifact.py"]),
        ("prepare-inputs-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_prepare_module_inputs.py"]),
        ("runtime-namespace", [sys.executable, "tools/validate_runtime_namespace.py"]),
        ("invisible-powers", [sys.executable, "tools/verify_invisible_powers.py"]),
        ("jawr-abi", [sys.executable, "tools/audit_jawr_target_abi.py"]),
        ("ans-abi", [sys.executable, "tools/audit_ans_target_abi.py"]),
        ("additional-abi", [sys.executable, "tools/audit_additional_target_abi.py"]),
        ("test-execution-inventory-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_test_execution_inventory.py"]),
        ("native-anchor-inventory-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_native_anchor_inventory.py"]),
        ("historical-abi", [sys.executable, "tools/audit_historical_target_abi.py"]),
        ("addon-linkage-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_addon_linkage.py"]),
        ("retained-addons", [sys.executable, "tools/audit_retained_addons.py"]),
        ("portable-anvil-abi", [sys.executable, "tools/audit_portable_anvil_abi.py", str(ROOT / "dependencies/enchanting-source"), str(inputs / "enchanting")]),
    ]
    run_checks(commands, inputs.parent / "diagnostics" / "static")

def resource_static(build):
    # Every modified Path can affect resource and namespace contracts.
    # Source-only ABI and provider audits are reusable only under shared CI's
    # exact unchanged-input classifier and successful full baseline.
    def unique_object(pairs):
        obj = {}
        for key, value in pairs:
            if key in obj:
                raise ValueError("duplicate JSON key: " + key)
            obj[key] = value
        return obj

    def invalid_constant(value):
        raise ValueError("invalid JSON numeric constant: " + value)

    paths = sorted((ROOT / "src/main/resources/data").glob("*/tyr_progression/paths/**/*.json"))
    if not paths:
        raise ValueError("no shipped Path JSON")
    for path in paths:
        try:
            if not isinstance(json.loads(path.read_text(encoding="utf-8"),
                                         object_pairs_hook=unique_object,
                                         parse_constant=invalid_constant), dict):
                raise ValueError("Path must be a JSON object")
        except ValueError as exc:
            raise ValueError(f"{path.relative_to(ROOT)}: {exc}") from exc
    run_checks([
        ("bounded-diagnostics-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_verify_module_checks.py"]),
        ("runtime-namespace", [sys.executable, "tools/validate_runtime_namespace.py"]),
        ("invisible-powers", [sys.executable, "tools/verify_invisible_powers.py"]),
        ("test-execution-inventory-tests", [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_test_execution_inventory.py"]),
    ], build / "diagnostics" / "static")


def evidence(build, resource_only=False):
    from test_execution_inventory import verify_execution
    root = ROOT / "src/main"
    files = sorted((build / "test-results/test").glob("TEST-*.xml"))
    totals = verify_execution(build / "verification/discovered-tests.json", files)
    # All required suites and no failures/errors/skips remain mandatory.
    assert not list((root / "java").rglob("CuriousScrollRegistration.java")), "Curious Scrolls now belong to Economy"
    assert totals["tests"] > 0 and not totals["skipped"] and not totals["failures"] and not totals["errors"], totals
    assert any("ConfigurationPublicationTest" in p.name for p in files)
    assert any("EnchantingProviderPolicyTest" in p.name for p in files)
    assert any("EncounterProviderPolicyTest" in p.name for p in files)
    if not resource_only:
        jars = list((build / "libs").glob("*.jar"))
        assert len(jars) == 1, jars
    assert any("ShippedPathValidationTest" in p.name for p in files)
    assert any("NativeSkillKeyCatalogTest" in p.name for p in files)
    assert not (root / "java/io/github/heatwaveqc/tyr/library").exists()
    assert not (root / "java/io/github/heatwaveqc/tyr/progression/foundation/ConfigurationPublication.java").exists()
    assert not (root / "java/io/github/heatwaveqc/tyr/progression/foundation/ProtectionGuards.java").exists()
    assert any("AreaMigrationTest" in p.name for p in files)
    assert any("EquipmentProjectionMigrationTest" in p.name for p in files)
    assert any("ConditionSpecTest" in p.name for p in files)
    assert any("SharedConditionAdoptionTest" in p.name for p in files)
    assert any("NativePhysiologyPolicyTest" in p.name for p in files)
    assert any("CommittedDebitTest" in p.name for p in files)
    assert any("ObservedPaymentTest" in p.name for p in files)
    assert any("PaymentReceiptPolicyTest" in p.name for p in files)
    assert any("NativeCompletionScopeTest" in p.name for p in files)
    assert any("NativeAttackScopeTest" in p.name for p in files)
    assert any("ScopedFellActorTest" in p.name for p in files)
    assert (root / "resources/tyr_progression_enchanting.mixins.json").is_file()
    assert not (root / "resources/tyr_progression_encounters.mixins.json").exists()
    assert (root / "resources/data/tmm_economy/recipe/arcane_discrimination.json").is_file()
    assert (root / "resources/assets/tyr_progression/dracolich/shared.mesh.json").is_file()
    print("PASS Progression JUnit", totals, "mode resource-only" if resource_only else "mode published")

if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in {"static", "evidence", "resource-static", "resource-evidence"}:
        raise SystemExit("usage: verify_module_checks.py static|evidence|resource-static|resource-evidence <directory>")
    mode, directory = sys.argv[1], Path(sys.argv[2]).resolve()
    if mode == "static":
        static(directory)
    elif mode == "resource-static":
        resource_static(directory)
    else:
        evidence(directory, resource_only=mode == "resource-evidence")
