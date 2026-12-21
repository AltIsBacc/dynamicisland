import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "next"
WORKFLOW = Path(__file__).resolve().parents[2] / ".github" / "workflows" / "ci.yml"


def next_job():
    text = WORKFLOW.read_text()
    marker = text.index("next-")
    return text[marker:]


class NextCi(unittest.TestCase):
    def test_next_job_installs_the_platform_the_host_compiles_against(self):
        job = next_job()
        self.assertIn("platforms;android-37.0", job)
        self.assertIn("build-tools;37.0.0", job)
        self.assertNotIn("platforms;android-36", job)

    def test_next_job_builds_app_and_runs_host_tests(self):
        job = next_job()
        self.assertRegex(job, r":host-systemui:test\w*UnitTest")
        self.assertIn(":app:assembleDebug", job)
        self.assertIn("scripts/check_next_apk.py", job)

    def test_next_build_files_use_artifacts_inside_next(self):
        host = (ROOT / "host-systemui" / "build.gradle.kts").read_text()
        app = (WORKFLOW.parents[2] / "app" / "build.gradle").read_text()
        self.assertNotIn("../../app/", host)
        self.assertNotIn("../../tools/", host)
        self.assertNotIn("ANDROID_HOME", host)
        self.assertNotIn("ANDROID_SDK_ROOT", host)
        self.assertNotIn("app/libs/", app)
        self.assertNotIn("'tools/framework-stubs", app)
        self.assertTrue((ROOT / "libs" / "xposed-api-82.jar").is_file())
        self.assertTrue((ROOT / "tools" / "framework-stubs" / "android" / "view" / "CompositionSamplingListener.java").is_file())

    def test_host_keeps_the_framework_stub_off_the_packaged_classpath(self):
        host = (ROOT / "host-systemui" / "build.gradle.kts").read_text()
        self.assertIn("compileOnly(files(compositionSamplingStubsJar", host)
        self.assertNotIn("src/main/java/android/view/CompositionSamplingListener.java", host)
        stub_copy = ROOT / "host-systemui" / "src" / "main" / "java" / "android" / "view" / "CompositionSamplingListener.java"
        self.assertFalse(stub_copy.exists())

    def test_host_tests_use_junit5(self):
        host = (ROOT / "host-systemui" / "build.gradle.kts").read_text()
        smoke = (ROOT / "host-systemui" / "src" / "test" / "kotlin" / "dev" / "android" / "dynamicisland" / "host" / "SmokeTest.kt").read_text()
        self.assertIn("useJUnitPlatform()", host)
        self.assertIn("org.junit.jupiter.api.Test", smoke)
        self.assertNotIn("org.junit.Test", smoke)


if __name__ == "__main__":
    unittest.main()
