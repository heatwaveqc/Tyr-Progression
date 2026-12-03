#!/usr/bin/env python3
"""Prepare exact product-owned compile inputs, or verify an existing local cache.

No installed mods, moving pack refs or release actions.
The archived Packwiz index is solely a hash-chain proof for eight provider pins.
"""
from concurrent.futures import ThreadPoolExecutor
import hashlib
from pathlib import Path
import sys
import tempfile
import zipfile

import fetch_enchanting_classpath as providers
import library_artifact as library

ROOT = Path(__file__).resolve().parents[1]
DONOR = ROOT / "dependencies/enchanting-source"

def verify_inputs(root, pins, lock):
    expected = {pin["filename"] for pin in pins}
    native = root / "enchanting"
    lib = root / "library"
    if root.is_symlink() or native.is_symlink() or lib.is_symlink():
        raise ValueError("Input directories cannot be symlinks")
    if {p.name for p in root.iterdir()} != {"enchanting", "library"}:
        raise ValueError("Unexpected module input directory entries")
    if {p.name for p in native.iterdir()} != expected:
        raise ValueError("Unexpected provider classpath entries")
    for pin in pins:
        name = pin["filename"]
        if Path(name).name != name or not name.endswith(".jar"):
            raise ValueError("Invalid provider filename")
        path = native / name
        download = pin["download"]
        algorithm = download["hash-format"]
        if algorithm not in {"sha1", "sha256", "sha512"} or path.is_symlink() or not path.is_file():
            raise ValueError("Invalid provider input: " + name)
        with path.open("rb") as stream:
            actual = hashlib.file_digest(stream, algorithm).hexdigest()
        if actual.lower() != download["hash"].lower() or not zipfile.is_zipfile(path):
            raise ValueError("Provider input digest/JAR mismatch: " + name)
        print(f"PASS exact compile pin {name}: {algorithm} {actual}", flush=True)
    jar = lib / f"tyr_library-{lock['version']}.jar"
    manifest = lib / "release-manifest.json"
    if {p.name for p in lib.iterdir()} != {jar.name, manifest.name} or any(p.is_symlink() for p in (jar, manifest)):
        raise ValueError("Unexpected Library inputs")
    library.verify_files(lock, jar, manifest)

def prepare(dest):
    lock = library.load_lock()
    if lock["status"] != "verified":
        raise ValueError("Published Library lock required")
    pins = providers.read_lock(DONOR)
    if dest.is_symlink():
        raise ValueError("Input destination cannot be a symlink")
    if dest.exists():
        if not dest.is_dir():
            raise ValueError("Input destination must be a directory")
        if any(dest.iterdir()):
            verify_inputs(dest, pins, lock)
            return
        # Gradle may create a declared output directory before Exec.
        dest.rmdir()
    dest.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=dest.parent) as tmp:
        stage = Path(tmp) / "prepared"
        native = stage / "enchanting"
        native.mkdir(parents=True)
        with ThreadPoolExecutor(max_workers=4) as pool:
            list(pool.map(lambda pin: providers.fetch(pin, native), pins))
        library.fetch(lock, stage / "library")
        verify_inputs(stage, pins, lock)
        stage.rename(dest)

if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("usage: prepare_module_inputs.py <Gradle verified input directory>")
    prepare(Path(sys.argv[1]))
