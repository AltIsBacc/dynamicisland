import unittest
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2] / "next"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class NextModuleShape(unittest.TestCase):
    def test_settings_declares_all_next_modules(self):
        settings = (ROOT / "settings.gradle.kts").read_text()
        for module in (":core", ":features", ":render", ":host-systemui", ":app"):
            self.assertIn('include("%s")' % module, settings)

    def test_host_is_a_library(self):
        build = (ROOT / "host-systemui" / "build.gradle.kts").read_text()
        self.assertIn("libs.plugins.android.library", build)
        self.assertNotIn("libs.plugins.android.application", build)
        self.assertNotIn("applicationId", build)

    def test_app_is_the_application_with_the_host_id(self):
        build = (ROOT / "app" / "build.gradle.kts").read_text()
        self.assertIn("libs.plugins.android.application", build)
        self.assertIn('applicationId = "dev.android.dynamicisland.host"', build)
        self.assertIn('implementation(project(":host-systemui"))', build)
        self.assertIn('implementation(project(":render"))', build)

    def test_app_manifest_declares_xposed_metadata_and_scope(self):
        manifest = ET.parse(ROOT / "app" / "src" / "main" / "AndroidManifest.xml").getroot()
        metadata = {
            node.get(ANDROID + "name"): node
            for node in manifest.iter("meta-data")
        }
        self.assertEqual("true", metadata["xposedmodule"].get(ANDROID + "value"))
        self.assertEqual("@string/xposed_description", metadata["xposeddescription"].get(ANDROID + "value"))
        self.assertEqual("93", metadata["xposedminversion"].get(ANDROID + "value"))
        self.assertEqual("@array/xposed_scope", metadata["xposedscope"].get(ANDROID + "resource"))
        scope = ET.parse(ROOT / "app" / "src" / "main" / "res" / "values" / "arrays.xml").getroot()
        items = [node.text for node in scope.iter("item")]
        self.assertIn("com.android.systemui", items)

    def test_render_is_an_empty_library_that_only_uses_core(self):
        build = (ROOT / "render" / "build.gradle.kts").read_text()
        self.assertIn("libs.plugins.android.library", build)
        self.assertIn('implementation(project(":core"))', build)
        dependencies = build.split("dependencies {", 1)[1]
        projects = [line.strip() for line in dependencies.splitlines() if "project(" in line]
        self.assertEqual(['implementation(project(":core"))'], projects)


if __name__ == "__main__":
    unittest.main()
