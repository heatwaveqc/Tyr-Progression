#!/usr/bin/env python3
"""Preserve the exact product checks in the Gradle check contract, for CI and release."""
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]

def static(inputs):
    commands = [
        [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_library_artifact.py"],
        [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_prepare_module_inputs.py"],
        [sys.executable, "tools/validate_runtime_namespace.py"],
        [sys.executable, "tools/verify_invisible_powers.py"],
        [sys.executable, "tools/audit_jawr_target_abi.py"],
        [sys.executable, "tools/audit_ans_target_abi.py"],
        [sys.executable, "tools/audit_additional_target_abi.py"],
        [sys.executable, "tools/audit_historical_target_abi.py"],
        [sys.executable, "-m", "unittest", "discover", "-s", "tools", "-p", "test_addon_linkage.py"],
        [sys.executable, "tools/audit_retained_addons.py"],
        [sys.executable, "tools/audit_portable_anvil_abi.py", str(ROOT / "dependencies/enchanting-source"), str(inputs / "enchanting")],
    ]
    for command in commands:
        subprocess.run(command, cwd=ROOT, check=True)

def evidence(build):
    import xml.etree.ElementTree as ET
    root = ROOT / "src/main"
    files = list((build / "test-results/test").glob("TEST-*.xml"))
    totals = {k: sum(int(ET.parse(p).getroot().get(k, "0")) for p in files) for k in ("tests", "failures", "errors", "skipped")}
    # One inactive AugmentState test retired under #10; all remaining gates unchanged.
    # 25 Curious Scroll/layout tests moved intact to Tyr Economy #8.
    assert not list((root / "java").rglob("CuriousScrollRegistration.java")), "Curious Scrolls now belong to Economy"
    assert totals["tests"] >= 801 and not totals["skipped"] and not totals["failures"] and not totals["errors"], totals
    assert any("ConfigurationPublicationTest" in p.name for p in files)
    assert any("EnchantingProviderPolicyTest" in p.name for p in files)
    assert any("EncounterProviderPolicyTest" in p.name for p in files)
    jars = list((build / "libs").glob("*.jar"))
    assert len(jars) == 1, jars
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
    print("PASS Progression JUnit", totals, "mode published")

if __name__ == "__main__":
    if len(sys.argv) != 3 or sys.argv[1] not in {"static", "evidence"}:
        raise SystemExit("usage: verify_module_checks.py static|evidence <directory>")
    (static if sys.argv[1] == "static" else evidence)(Path(sys.argv[2]).resolve())
