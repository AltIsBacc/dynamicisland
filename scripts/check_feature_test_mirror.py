import os
import sys

ROOT = os.path.join("next", "features", "src")
MAIN = os.path.join(ROOT, "main", "kotlin", "dev", "android", "dynamicisland", "features")
TEST = os.path.join(ROOT, "test", "kotlin", "dev", "android", "dynamicisland", "features")


def feature_dirs(base):
    if not os.path.isdir(base):
        return set()
    return {name for name in os.listdir(base)
            if os.path.isdir(os.path.join(base, name))}


def main():
    main_dirs = feature_dirs(MAIN)
    test_dirs = feature_dirs(TEST)
    missing_tests = main_dirs - test_dirs
    orphan_tests = test_dirs - main_dirs
    ok = True
    if missing_tests:
        ok = False
        print("Features missing mirrored test folder:", sorted(missing_tests))
    if orphan_tests:
        ok = False
        print("Test folders with no matching feature:", sorted(orphan_tests))
    if ok:
        print("Feature/test mirror OK:", sorted(main_dirs))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())