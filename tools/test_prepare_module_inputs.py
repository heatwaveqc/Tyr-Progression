import hashlib
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

import prepare_module_inputs as prep

class PreparedInputsTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name) / "prepared"
        native = self.root / "enchanting"
        native.mkdir(parents=True)
        self.provider = native / "provider.jar"
        with zipfile.ZipFile(self.provider, "w") as z:
            z.writestr("entry", "fixture")
        self.pins = [{"filename": "provider.jar", "download": {
            "hash-format": "sha256", "hash": hashlib.sha256(self.provider.read_bytes()).hexdigest()
        }}]
        lib = self.root / "library"
        lib.mkdir()
        (lib / "tyr_library-0.2.0.jar").touch()
        (lib / "release-manifest.json").write_text("{}")
        self.lock = {"version": "0.2.0"}
        mock = patch.object(prep.library, "verify_files")
        self.verify_library = mock.start()
        self.addCleanup(mock.stop)

    def test_verified_cache_delegates_library_receipt(self):
        prep.verify_inputs(self.root, self.pins, self.lock)
        self.verify_library.assert_called_once()

    def test_tampered_provider_rejected_before_library(self):
        self.provider.write_bytes(b"tampered")
        with self.assertRaises(ValueError):
            prep.verify_inputs(self.root, self.pins, self.lock)
        self.verify_library.assert_not_called()

    def test_extra_provider_rejected(self):
        (self.provider.parent / "unexpected.jar").touch()
        with self.assertRaises(ValueError):
            prep.verify_inputs(self.root, self.pins, self.lock)

    def test_archived_pack_lock_has_eight_exact_pins(self):
        self.assertEqual(8, len(prep.providers.read_lock(prep.DONOR)))

if __name__ == "__main__":
    unittest.main()
