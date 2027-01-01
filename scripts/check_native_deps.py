#!/usr/bin/env python3
"""Native dependency closure guard.

Every DT_NEEDED entry of every .so shipped in the APK (jni libs and
asset plugins alike) must resolve to either another shipped .so or an
Android system library. A missing entry is a launch-time
UnsatisfiedLinkError that no JVM test can see -- alpha.5 shipped
without libopenxr_loader.so (needed by libWPEWebKit-2.0.so) and
crashed instantly on device while CI was green. This guard makes that
class of defect fail CI instead.

Usage: check_native_deps.py <apk-or-aar> [more...]
       check_native_deps.py <dir-containing-apks>
"""
import collections
import struct
import sys
import zipfile
from pathlib import Path

# Android system libraries an app may link against (public NDK surface
# plus the platform libs the engine links). Anything else must ship.
SYSTEM_LIBS = {
    "libEGL.so",
    "libGLESv2.so",
    "libGLESv3.so",
    "libOpenSLES.so",
    "libaaudio.so",
    "libandroid.so",
    "libc.so",
    "libdl.so",
    "libjnigraphics.so",
    "liblog.so",
    "libm.so",
    "libmediandk.so",
    "libsync.so",
    "libvulkan.so",
    "libz.so",  # also shipped by the engine; system copy is fine too
}


def needed(data: bytes):
    """DT_NEEDED entries of an ELF64 shared object, via program headers."""
    if data[:4] != b"\x7fELF" or data[4] != 2:
        return []
    e_phoff = struct.unpack_from("<Q", data, 0x20)[0]
    e_phentsize, e_phnum = struct.unpack_from("<HH", data, 0x36)
    loads = []
    dyn = None
    for i in range(e_phnum):
        off = e_phoff + i * e_phentsize
        p_type, _flags, p_offset, p_vaddr, _paddr, p_filesz, _memsz, _align = (
            struct.unpack_from("<IIQQQQQQ", data, off)
        )
        if p_type == 1:  # PT_LOAD
            loads.append((p_vaddr, p_offset, p_filesz))
        elif p_type == 2:  # PT_DYNAMIC
            dyn = (p_offset, p_filesz)
    if dyn is None:
        return []

    def v2o(v):
        for va, off, sz in loads:
            if va <= v < va + sz:
                return off + (v - va)
        return v

    tags = collections.defaultdict(list)
    for j in range(dyn[1] // 16):
        tag, val = struct.unpack_from("<qQ", data, dyn[0] + j * 16)
        if tag == 0:
            break
        tags[tag].append(val)
    if 5 not in tags:  # DT_STRTAB
        return []
    strtab = v2o(tags[5][0])
    out = []
    for val in tags.get(1, []):  # DT_NEEDED
        end = data.index(b"\0", strtab + val)
        out.append(data[strtab + val : end].decode())
    return out


def check(path: Path) -> int:
    with zipfile.ZipFile(path) as z:
        libs = [n for n in z.namelist() if n.endswith(".so")]
        shipped = {n.rsplit("/", 1)[-1] for n in libs}
        missing = collections.defaultdict(list)
        for name in libs:
            for dep in needed(z.read(name)):
                if dep not in shipped and dep not in SYSTEM_LIBS:
                    missing[dep].append(name)
    print(f"{path.name}: {len(libs)} native libs, {len(shipped)} unique")
    if missing:
        for dep, users in sorted(missing.items()):
            print(f"  MISSING {dep} needed by {len(users)}: {users[:4]}")
        print("FAIL: unresolved native dependencies would crash at load time")
        return 1
    print("OK: every DT_NEEDED resolves to a shipped or system library")
    return 0


def main(argv):
    targets = []
    for arg in argv[1:]:
        p = Path(arg)
        if p.is_dir():
            targets.extend(sorted(p.glob("*.apk")))
        else:
            targets.append(p)
    if not targets:
        print("no APK given", file=sys.stderr)
        return 2
    return max(check(t) for t in targets)


if __name__ == "__main__":
    sys.exit(main(sys.argv))
