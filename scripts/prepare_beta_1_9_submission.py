#!/usr/bin/env python3
"""One-off packaging review for the accepted 1.9 beta. Never reads author credentials."""
import hashlib, io, json, pathlib, re, urllib.request, zipfile

def sha(data): return hashlib.sha256(data).hexdigest()
def gitblob(data): return hashlib.sha1(b"blob "+str(len(data)).encode()+b"\0"+data).hexdigest()
def download(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"Shatsu-release-review/1"}),timeout=40) as r:
        data=r.read(8*1024*1024+1)
    assert 0<len(data)<=8*1024*1024, url
    return data

request=json.loads(pathlib.Path("release/submit-beta-1.9.json").read_text())
assert request["requested_submission"] and request["user_runtime_accepted"] and not request["publish_on_approval"]
assert request["version"]=="0.1.0-beta.1.9" and request["minecraft"]=="26.3"
prepared=list(pathlib.Path("prepared").glob("*.jar"))
tested=list(pathlib.Path("tested").glob("*.jar"))
assert len(prepared)==len(tested)==1
raw=prepared[0].read_bytes()
original=tested[0].read_bytes()
assert sha(raw)==request["sha256"]
assert sha(original)=="13d9b241ca2b4a785882d134cf11a1962855cf836df27985b1e07f954b61f58d"
prefix="META-INF/shatsu/third-party/"
missing_sources={
    "AiffAudioOutputStream":"2c8bf5d80e9174ae2f31df75daf3c922e16adfe7",
    "AiffTool":"35ea8ab31f8e9b31e4c08ca8bde0eb29643e9e4e",
    "AuAudioOutputStream":"6d8ffa5ae21604decf336b1aeef60e9f5424b067",
    "AuTool":"7944c92dbee99aeca9a7a0b92fd5b5542d2969c1",
    "WaveAudioOutputStream":"1e3769c23cf71687bc45adfb7e856ec64d92e3a7",
    "WaveTool":"bccc745d016f00635d6c0282f625a811cccb3fdd",
}
supplement={}
for name,digest in missing_sources.items():
    path="org/tritonus/sampled/file/"+name+".java"
    url="https://raw.githubusercontent.com/pdudits/soundlibs/tritonus-share-0.3.7.4/tritonus-cvs/src/classes/"+path
    data=download(url)
    assert gitblob(data)==digest and b"package org.tritonus.sampled.file" in data, path
    assert b"General Public License" in data, path
    supplement[path]=data
parents={}
for group,artifact,version in [("com/googlecode/soundlibs","soundlibs","1.4"),("org/jflac","jflac-parent","1.5.2")]:
    stem=artifact+"-"+version
    data=download("https://repo.maven.apache.org/maven2/"+group+"/"+artifact+"/"+version+"/"+stem+".pom")
    assert b"<project" in data and b"</project>" in data
    parents[stem+".pom"]=data
with zipfile.ZipFile(io.BytesIO(original)) as old, zipfile.ZipFile(io.BytesIO(raw)) as jar:
    assert len(jar.namelist())==len(set(jar.namelist()))
    assert all(old.read(n)==jar.read(n) for n in old.namelist())
    assert all(n.startswith(prefix) for n in set(jar.namelist())-set(old.namelist()))
    meta=json.loads(jar.read("fabric.mod.json"))
    assert meta["version"]==request["version"] and meta["id"]=="shatsu_music"
    assert meta["depends"]["minecraft"]=="~26.3"
    report=json.loads(jar.read(prefix+"report.json"))
    assert not report["errors"] and len(report["dependencies"])==6
    assert b"Version 2.1" in jar.read(prefix+"LGPL-2.1.txt")
    assert b"Version 2.0" in jar.read(prefix+"Apache-2.0.txt")
    assert len([n for n in jar.namelist() if n.startswith("assets/shatsu_music/licenses/") and n.endswith(".txt")])==15
    assert report["filter_sha256"]==sha(jar.read("assets/shatsu_music/browser/player-filter.js"))
    for row in report["dependencies"]:
        _,name,v=row["coordinate"].split(":")
        stem=name+"-"+v
        nested=[j["file"] for j in meta["jars"] if j["file"].endswith("/"+stem+".jar")]
        assert len(nested)==1 and row["class_bytes_match"] and set(row["changed_entries"])<={"fabric.mod.json"}
        binary=jar.read(nested[0]); source=jar.read(prefix+stem+"/"+stem+"-sources.jar")
        assert sha(binary)==row["nested_sha256"] and sha(source)==row["sources_sha256"]
        with zipfile.ZipFile(io.BytesIO(binary)) as b, zipfile.ZipFile(io.BytesIO(source)) as s:
            required={n.split("$")[0].split(".class")[0]+".java" for n in b.namelist() if n.endswith(".class") and not n.endswith("module-info.class")}
            available=set(s.namelist())
            if name=="tritonus-share": available.update(supplement)
            if name=="snakeyaml":
                # Apache-licensed multi-release classes do not impose LGPL source requirements.
                required={re.sub(r"^META-INF/versions/\d+/","",n) for n in required}
            assert required<=available,(stem,sorted(required-available))
    output=pathlib.Path("submission")
    output.mkdir(exist_ok=True)
    path=output/"shatsu_music-0.1.0-beta.1.9+mc26.3.jar"
    with zipfile.ZipFile(path,"w",zipfile.ZIP_DEFLATED) as dst:
        for item in jar.infolist(): dst.writestr(item,jar.read(item))
        for name,data in supplement.items():
            dst.writestr(prefix+"tritonus-share-0.3.7.4/supplemental-source/"+name,data)
        for name,data in parents.items(): dst.writestr(prefix+"parent-poms/"+name,data)
        dst.writestr(prefix+"SOURCE_AND_REPLACEMENT.txt", """Bundled third-party libraries and corresponding source material
============================================================
The nested libraries are separate Java archives. Their upstream bytecode is unchanged;
Fabric metadata was added by Loom. This package contains the source archives, their
original copyright/license headers, dependency POMs, parent POMs, LGPL 2.1 and
Apache 2.0 texts, and the upstream comparison report. Six files omitted from the
Tritonus Maven source archive are included in supplemental-source/ with original
headers, retrieved from the upstream release tag tritonus-share-0.3.7.4 and verified
against its Git blob IDs. Font notices remain in assets/shatsu_music/licenses/.

Source/build references: https://github.com/pdudits/soundlibs (soundlibs-1.4 and
component release tags), https://github.com/nguillaumin/jflac (1.5.2),
https://central.sonatype.com/artifact/org.yaml/snakeyaml/2.5 .
Exact Maven coordinates and source hashes are in report.json. Extract the source
archives with supplemental-source overlaid into the corresponding source directory.
Use the included published POMs and parent POMs with the upstream build layout;
for Soundlibs, retain tritonus-cvs/src/classes and component directories.
Install parent POMs non-recursively when necessary and use the upstream compatible
Java/Maven toolchain. Build scripts are also available in those upstream release trees.

Users may modify/rebuild the LGPL libraries and replace the compatible nested JAR
in a copy of Shatsu. The path is specified by fabric.mod.json's jars array.
Keep the nested Fabric mod metadata (copy fabric.mod.json from the original nested
archive if the upstream build does not include it), replace that nested archive at
the same path, and retain the other outer JAR entries. No restrictions are imposed
on reverse engineering to debug modifications to these LGPL components. The source
archive headers and applicable license texts govern third-party material. Shatsu's
original code license is not changed by these notices.
""")
with zipfile.ZipFile(path) as out, zipfile.ZipFile(io.BytesIO(original)) as old:
    assert all(old.read(n)==out.read(n) for n in old.namelist())
    assert out.testzip() is None
print("Prepared tested runtime with supplemental source coverage and notices:",sha(path.read_bytes()))
