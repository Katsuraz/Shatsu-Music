#!/usr/bin/env python3
"""Gather exact dependency evidence for human release review, not legal clearance."""
import hashlib
import io
import json
import pathlib
import re
import sys
import urllib.request
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
MAVEN = "https://repo.maven.apache.org/maven2/"
LIMIT = 24 * 1024 * 1024
COORDINATES = (
    ("com.googlecode.soundlibs", "mp3spi", "1.9.5.4"),
    ("com.googlecode.soundlibs", "jlayer", "1.0.1.4"),
    ("com.googlecode.soundlibs", "jorbis", "0.0.17.4"),
    ("com.googlecode.soundlibs", "tritonus-share", "0.3.7.4"),
    ("org.jflac", "jflac-codec", "1.5.2"),
    ("org.yaml", "snakeyaml", "2.5"),
)
def digest(data):
    return hashlib.sha256(data).hexdigest()

def download(url):
    req = urllib.request.Request(url, headers={"User-Agent": "Shatsu-release-audit/1"})
    with urllib.request.urlopen(req, timeout=30) as response:
        data = response.read(LIMIT + 1)
    if not data or len(data) > LIMIT:
        raise ValueError("Empty or oversized upstream artifact: " + url)
    return data

def entries(data):
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        files = [n for n in z.namelist() if not n.endswith("/")]
        if len(files) != len(set(files)):
            raise ValueError("Duplicate ZIP members")
        return {n: digest(z.read(n)) for n in files}

def notices(data, folder, prefix):
    found = []
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        for i, n in enumerate(z.namelist()):
            if n.endswith("/") or not re.search(r"(license|licence|copying|copyright|notice)", n, re.I):
                continue
            if z.getinfo(n).file_size > 1024 * 1024:
                continue
            if n.endswith((".class", ".java")):
                continue
            name = prefix + "-" + str(i) + "-" + pathlib.PurePosixPath(n).name
            (folder / name).write_bytes(z.read(n))
            found.append(n)
    return found

def main():
    jars = list((ROOT / "build/libs").glob("*.jar"))
    jars = [j for j in jars if not j.name.endswith(("-sources.jar", "-dev.jar", "-javadoc.jar"))]
    if len(jars) != 1:
        raise ValueError("Expected exactly one runtime JAR")
    out = ROOT / "build/release-audit"
    out.mkdir(parents=True, exist_ok=True)
    jar = jars[0].read_bytes()
    report = {"runtime": jars[0].name, "sha256": digest(jar), "dependencies": [], "errors": [], "warnings": [],
              "status": "Evidence only; human redistribution and runtime gates remain"}
    with zipfile.ZipFile(io.BytesIO(jar)) as z:
        metadata = json.loads(z.read("fabric.mod.json"))
        report["version"] = metadata["version"]
        report["font_notices"] = [n for n in z.namelist() if "/licenses/" in n and n.endswith(".txt")]
        report["filter_sha256"] = digest(z.read("assets/shatsu_music/browser/player-filter.js"))
        for group, artifact, version in COORDINATES:
            stem = artifact + "-" + version
            folder = out / stem
            folder.mkdir(exist_ok=True)
            url = MAVEN + group.replace(".", "/") + "/" + artifact + "/" + version + "/"
            row = {"coordinate": ":".join((group, artifact, version)), "url": url}
            report["dependencies"].append(row)
            try:
                paths = [x["file"] for x in metadata.get("jars", []) if pathlib.PurePosixPath(x["file"]).name == stem + ".jar"]
                if len(paths) != 1:
                    raise ValueError("Missing or duplicate nested jar: " + stem)
                nested = z.read(paths[0])
                row["nested_sha256"] = digest(nested)
                original = download(url + stem + ".jar")
                source = download(url + stem + "-sources.jar")
                pom = download(url + stem + ".pom")
                (folder / (stem + "-sources.jar")).write_bytes(source)
                (folder / (stem + ".pom")).write_bytes(pom)
                row["upstream_sha256"] = digest(original)
                row["sources_sha256"] = digest(source)
                a, b = entries(original), entries(nested)
                row["changed_entries"] = sorted(k for k in a.keys() | b.keys() if a.get(k) != b.get(k))
                row["class_bytes_match"] = all(a.get(k) == b.get(k) for k in a.keys() | b.keys() if k.endswith(".class"))
                row["source_java_files"] = sum(k.endswith(".java") for k in entries(source))
                row["binary_notices"] = notices(original, folder, "binary")
                row["source_notices"] = notices(source, folder, "source")
                if not row["class_bytes_match"] or not row["source_java_files"]:
                    raise ValueError("Class mismatch or missing Java sources: " + stem)
            except Exception as e:
                report["errors"].append(stem + ": " + str(e))
        for name, url in (
            ("LGPL-2.1.txt", "https://www.gnu.org/licenses/old-licenses/lgpl-2.1.txt"),
            ("Apache-2.0.txt", "https://www.apache.org/licenses/LICENSE-2.0.txt"),
        ):
            try:
                data = download(url)
                if len(data) < 5000 or b"<html" in data[:500].lower():
                    raise ValueError("Unexpected license response")
                (out / name).write_bytes(data)
            except Exception as e:
                report["warnings"].append(name + ": unavailable from upstream during this run: " + str(e))
    (out / "report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))
    if report["errors"]:
        sys.exit(1)

if __name__ == "__main__":
    main()
