import importlib.util
from pathlib import Path
import struct
import tempfile
import unittest
import zipfile

SCRIPT = Path(__file__).resolve().parents[1] / "check_next_apk.py"


def load():
    spec = importlib.util.spec_from_file_location("check_next_apk", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def make_dex(descriptor):
    """Build the smallest dex header that defines one class."""
    encoded = descriptor.encode("utf-8")
    header = bytearray(112)
    header[0:8] = b"dex\n035\0"
    string_ids_off = 112
    type_ids_off = string_ids_off + 4
    class_defs_off = type_ids_off + 4
    string_data_off = class_defs_off + 32
    struct.pack_into("<II", header, 56, 1, string_ids_off)
    struct.pack_into("<II", header, 64, 1, type_ids_off)
    struct.pack_into("<II", header, 96, 1, class_defs_off)
    body = bytearray()
    body += struct.pack("<I", string_data_off)
    body += struct.pack("<I", 0)
    body += struct.pack("<I", 0) + bytes(28)
    body += bytes([len(encoded)]) + encoded + b"\0"
    return bytes(header) + bytes(body)


class NextApkChecks(unittest.TestCase):
    def setUp(self):
        self.module = load()

    def make_apk(self, files):
        temporary = tempfile.NamedTemporaryFile(suffix=".apk", delete=False)
        temporary.close()
        with zipfile.ZipFile(temporary.name, "w") as apk:
            for name, data in files.items():
                apk.writestr(name, data)
        self.addCleanup(Path(temporary.name).unlink)
        return temporary.name

    def test_good_apk_has_entry_asset_and_no_stub(self):
        apk = self.make_apk({
            "assets/xposed_init": "dev.android.dynamicisland.host.HookEntry_YukiHookXposedInit",
            "classes.dex": make_dex("Ldev/android/dynamicisland/host/HookEntry;"),
        })
        self.assertEqual([], self.module.check(apk))

    def test_missing_entry_asset_is_rejected(self):
        apk = self.make_apk({"classes.dex": make_dex("Lfoo/Bar;")})
        self.assertTrue(any("xposed_init" in p for p in self.module.check(apk)))

    def test_empty_entry_asset_is_rejected(self):
        apk = self.make_apk({"assets/xposed_init": " \n", "classes.dex": make_dex("Lfoo/Bar;")})
        self.assertTrue(any("empty" in p for p in self.module.check(apk)))

    def test_packaged_framework_stub_is_rejected(self):
        apk = self.make_apk({
            "assets/xposed_init": "entry",
            "classes.dex": make_dex("Landroid/view/CompositionSamplingListener;"),
        })
        self.assertTrue(any("stub" in p for p in self.module.check(apk)))

    def test_reference_to_stub_is_not_a_definition(self):
        self.assertEqual(
            ["Ldev/android/dynamicisland/island/window/PillCompositionListener;"],
            self.module.defined_classes(make_dex("Ldev/android/dynamicisland/island/window/PillCompositionListener;")),
        )

    def test_missing_apk_is_reported(self):
        self.assertTrue(self.module.check("/no/such/file.apk"))


if __name__ == "__main__":
    unittest.main()
