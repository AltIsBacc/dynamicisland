"""Check the built Kotlin rewrite APK for its Xposed entry and stray stubs."""

import struct
import sys
import zipfile

ENTRY_ASSET = "assets/xposed_init"
STUB_CLASS = "Landroid/view/CompositionSamplingListener;"


def _uleb128(data, offset):
    result = 0
    shift = 0
    while True:
        byte = data[offset]
        offset += 1
        result |= (byte & 0x7F) << shift
        if byte < 0x80:
            return result, offset
        shift += 7


def _dex_string(data, string_ids_off, index):
    offset = struct.unpack_from("<I", data, string_ids_off + index * 4)[0]
    _, position = _uleb128(data, offset)
    end = data.index(0, position)
    return data[position:end].decode("utf-8", "replace")


def defined_classes(dex):
    if len(dex) < 112 or not dex.startswith(b"dex\n"):
        return []
    string_ids_size, string_ids_off = struct.unpack_from("<II", dex, 56)
    type_ids_size, type_ids_off = struct.unpack_from("<II", dex, 64)
    class_defs_size, class_defs_off = struct.unpack_from("<II", dex, 96)
    names = []
    for index in range(class_defs_size):
        class_idx = struct.unpack_from("<I", dex, class_defs_off + index * 32)[0]
        if class_idx >= type_ids_size:
            continue
        type_idx = struct.unpack_from("<I", dex, type_ids_off + class_idx * 4)[0]
        if type_idx >= string_ids_size:
            continue
        names.append(_dex_string(dex, string_ids_off, type_idx))
    return names


def check(apk_path):
    problems = []
    try:
        apk = zipfile.ZipFile(apk_path)
    except (OSError, zipfile.BadZipFile) as error:
        return ["cannot open APK %s: %s" % (apk_path, error)]
    with apk:
        names = set(apk.namelist())
        if ENTRY_ASSET not in names:
            problems.append("%s is missing from the APK" % ENTRY_ASSET)
        else:
            entry = apk.read(ENTRY_ASSET).decode("utf-8", "replace").strip()
            if not entry:
                problems.append("%s is empty" % ENTRY_ASSET)
        dex_files = [name for name in names if name.endswith(".dex")]
        if not dex_files:
            problems.append("the APK has no dex file")
        for name in dex_files:
            if STUB_CLASS in defined_classes(apk.read(name)):
                problems.append("compile-only stub is packaged in %s" % name)
    return problems


def main(argv):
    apk_path = argv[1] if len(argv) > 1 else "next/app/build/outputs/apk/debug/app-debug.apk"
    problems = check(apk_path)
    for problem in problems:
        print(problem)
    if problems:
        return 1
    print("Rewrite APK OK: %s has %s and no framework stub" % (apk_path, ENTRY_ASSET))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
