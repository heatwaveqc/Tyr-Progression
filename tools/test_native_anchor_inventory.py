import json
from pathlib import Path
import tempfile
import unittest
from dataclasses import replace

from native_anchor_inventory import inventory, reconcile, verify_anchor
from audit_mixin_anchors import match_selector, count_call


class NativeAnchorInventoryTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.java = self.root / "src/main/java/example/mixin"
        self.java.mkdir(parents=True)
        resources = self.root / "src/main/resources"
        resources.mkdir(parents=True)
        self.config = resources / "example.mixins.json"
        metadata = self.root / "src/main/templates/META-INF/neoforge.mods.toml"
        metadata.parent.mkdir(parents=True)
        metadata.write_text('[[mixins]]\nconfig="example.mixins.json"\n')
        self.configure(["First"])
        self.source("First", '@Mixin(targets="native.One")\nclass First {\n'
                    '@WrapOperation(method="work()V", at=@At(value="INVOKE",target="Lnative/One;run()V"))\n'
                    'void hook() {} }')

    def configure(self, members, client=()):
        self.config.write_text(json.dumps({"package": "example.mixin", "mixins": members, "client": list(client)}))

    def source(self, name, code):
        (self.java / (name + ".java")).write_text("package example.mixin;\n" + code)

    def census(self):
        return inventory(self.root, "native.")

    def test_extension_and_multi_target_constants(self):
        old = self.census()
        self.configure(["First"], ["Second"])
        self.source("Second", '@Mixin(targets={"native.One","native.Two"})\nclass Second {\n'
                    'static final String METHOD="work()V"; static final String CALL="Lnative/One;run()V";\n'
                    '@WrapOperation(method=METHOD, at=@At(value="INVOKE",target=CALL,ordinal=1)) void hook() {} }')
        new = self.census()
        self.assertTrue(set(old) < set(new))
        self.assertEqual({"native.One", "native.Two"}, {a.owner for a in new if a.side == "client"})
        self.assertTrue(all(a.target == "Lnative/One;run()V" for a in new))
        reconcile(new, list(reversed(new)))

    def test_unregistered_and_duplicate(self):
        self.configure([])
        with self.assertRaisesRegex(ValueError, "unregistered"):
            self.census()
        self.configure(["First", "First"])
        with self.assertRaisesRegex(ValueError, "duplicate"):
            self.census()

    def test_unsupported_selector_and_annotation(self):
        for annotation in ('@Inject(method=unknown,at=@At("HEAD"))',
                           '@FutureInjector(method="work()V")'):
            self.source("First", '@Mixin(targets="native.One") class First {' + annotation + ' void hook() {} }')
            with self.assertRaisesRegex(ValueError, "unsupported"):
                self.census()

    def test_same_count_substitution_and_missing_evidence(self):
        expected = self.census()
        for actual in ([], [replace(expected[0], owner="native.Other")], expected + expected):
            with self.assertRaisesRegex(ValueError, "coverage mismatch"):
                reconcile(expected, actual)

    def test_target_and_ordinal(self):
        anchor, = self.census()
        parts = [("work", "()V", ["  1: invokevirtual #1 // Method run:()V"])]
        verify_anchor(anchor, parts, match_selector, count_call)
        for bad in (replace(anchor, ordinal=1), replace(anchor, target="Lnative/One;missing()V")):
            with self.assertRaisesRegex(ValueError, "target/ordinal"):
                verify_anchor(bad, parts, match_selector, count_call)
        with self.assertRaisesRegex(ValueError, "method"):
            verify_anchor(anchor, [], match_selector, count_call)

    def test_comment_does_not_create_hook(self):
        self.source("First", '@Mixin(targets="native.One") class First {'
                    '/* @FutureInjector(method="bogus") */ @Inject(method="work()V",at=@At("HEAD")) void hook() {} }')
        self.assertEqual("Inject", self.census()[0].annotation)


if __name__ == "__main__":
    unittest.main()
