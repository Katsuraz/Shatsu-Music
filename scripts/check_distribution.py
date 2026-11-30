#!/usr/bin/env python3
"""Check the distribution artifact, independently of Java unit/self-tests."""
import io
import json
import pathlib
import re
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
version = re.search(r"(?m)^version=(.+)$", (ROOT / "gradle.properties").read_text()).group(1).strip()
jars = [p for p in (ROOT / "build/libs").glob("*.jar") if not p.name.endswith("-sources.jar")]
if len(jars) != 1:
    raise SystemExit(f"Expected exactly one runtime JAR, found {jars}")
with zipfile.ZipFile(jars[0]) as z:
    names = set(z.namelist())
    meta = json.loads(z.read("fabric.mod.json"))
    assert meta["id"] == "shatsu_music" and meta["version"] == version
    assert meta["environment"] == "client"
    for name in names:
        if name.endswith(".class") and name.startswith("io/github/katsuraz/shatsu/"):
            assert int.from_bytes(z.read(name)[6:8], "big") <= 65, name
    assert meta["depends"]["minecraft"] == "1.21.11"
    assert meta["depends"]["java"] == ">=21"
    assert "fabric-api" in meta["depends"]
    assert "mcef-modern" in meta["suggests"] and "mcef-modern" not in meta["depends"]
    for entry in meta["entrypoints"]["client"]:
        assert entry.replace(".", "/") + ".class" in names, entry
    for mixin in meta.get("mixins", []):
        assert (mixin if isinstance(mixin, str) else mixin["config"]) in names
    fonts = {p.rsplit("/", 1)[-1][:-4] for p in names if p.startswith("assets/shatsu_music/font/") and p.endswith(".ttf")}
    assert len(fonts) == 15, fonts
    for font in fonts:
        license_path = "assets/shatsu_music/licenses/" + font + ".txt"
        assert license_path in names and len(z.read(license_path)) > 100, license_path
    nested = [j["file"] for j in meta.get("jars", [])]
    assert len(nested) == len(set(nested)), nested
    for dependency in ("mp3spi", "jlayer", "jorbis", "tritonus-share", "jflac-codec", "snakeyaml"):
        matches = [p for p in nested if pathlib.PurePosixPath(p).name.startswith(dependency + "-")]
        assert len(matches) == 1, (dependency, nested)
        with zipfile.ZipFile(io.BytesIO(z.read(matches[0]))) as lib:
            assert any(p.endswith(".class") for p in lib.namelist()), matches[0]
    assert all(p.startswith("META-INF/jars/") and p in names for p in nested)
    assert not any(pathlib.PurePosixPath(p).name.startswith(("mcef-", "fabric-api-", "sound-physics-remastered-")) for p in nested)
    assert "META-INF/shatsu/THIRD_PARTY_REVIEW.md" in names
print(f"Distribution structure passed: {jars[0].name}, {len(fonts)} fonts, {len(nested)} nested JARs")
print("This check is not a license clearance or an in-game test.")
