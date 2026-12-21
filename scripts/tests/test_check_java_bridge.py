import importlib.util
from pathlib import Path
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "scripts" / "check_java_bridge.py"
WORKFLOW = ROOT / ".github" / "workflows" / "ci.yml"


def load():
    spec = importlib.util.spec_from_file_location("check_java_bridge", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class JavaBridgeChecks(unittest.TestCase):
    def setUp(self):
        self.module = load()

    def make_tree(self, files):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        root = Path(temporary.name) / "next"
        for name, text in files.items():
            path = root / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text)
        return root

    def test_counts_only_java_sources_outside_build_outputs(self):
        root = self.make_tree({
            "host/A.java": "class A {\n}\n",
            "host/B.java": "class B {\n\n}\n",
            "host/build/Generated.java": "x\ny\nz\n",
            "host/notes.txt": "not java\n",
        })
        self.assertEqual(5, self.module.count_lines(root))

    def test_growth_beyond_baseline_is_rejected(self):
        root = self.make_tree({"host/A.java": "class A {\n}\n"})
        baseline = self.module.count_lines(root) - 1
        ok, actual, message = self.module.check(root, baseline)
        self.assertFalse(ok)
        self.assertEqual(2, actual)
        self.assertIn("grew", message)

    def test_same_or_smaller_count_passes(self):
        root = self.make_tree({"host/A.java": "class A {\n}\n"})
        ok, _, _ = self.module.check(root, 2)
        self.assertTrue(ok)
        ok, actual, message = self.module.check(root, 5)
        self.assertTrue(ok)
        self.assertEqual(2, actual)
        self.assertIn("lower", message)

    def test_repository_tree_respects_the_recorded_baseline(self):
        baseline = self.module.read_baseline(ROOT / "next" / "java-bridge-baseline.txt")
        ok, actual, message = self.module.check(ROOT / "next", baseline)
        self.assertTrue(ok, message)
        self.assertEqual(actual, baseline)

    def test_ci_runs_the_java_bridge_check(self):
        self.assertIn("scripts/check_java_bridge.py", WORKFLOW.read_text())


if __name__ == "__main__":
    unittest.main()
