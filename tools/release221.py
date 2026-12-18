"""Build 2.2.1 on top of the published 2.2.0 animation and sound assets. Python 3.9+, JDK 21."""
from pathlib import Path
import hashlib
import json
import subprocess
import tempfile
import zipfile

root = Path(__file__).resolve().parents[1]
src = root / "src/main/java/com/katanaslendarias"
resources = root / "src/main/resources/assets/katanaslendarias"
base = root / "libs/tsukikage-2.2.0.jar"
dest = root / "build/libs/tsukikage-2.2.1.jar"
if hashlib.sha256(base.read_bytes()).hexdigest() != "cdc43f05ed8a7fa2b3aacc55bbc5fd24c3e9cd4e90de9f0ddbe06daadd75c969":
    raise ValueError("Expected the original v2.2.0 GitHub release")
cp = (root / "build/release-classpath.txt").read_text("utf8")
dest.parent.mkdir(parents=True, exist_ok=True)
with tempfile.TemporaryDirectory() as tmp:
    work = Path(tmp)
    classes = work / "classes"
    hud = (src / "client/KLHud.java").read_text("utf8")
    method = "public static void cooldown(int slot, int left, int total) {"
    if hud.count(method) != 1:
        raise ValueError("Check the KLHud cooldown callback")
    # These two renderers are only present in the published version.
    callbacks = """
        if(slot >= 0 && slot < 10) {com.katanaslendarias.client.combo.BladeMotion.skill(slot,left,total);com.katanaslendarias.client.fx.Arts.cooldown(slot,left,total);}"""
    (work / "KLHud.java").write_text(hud.replace(method, method + callbacks), "utf8")
    sources = ["entity/BossPace", "entity/TempleBoss", "entity/BattleCue", "registry/KLSounds",
               "combat/Juggle", "combat/Training", "client/BreakawayClient", "client/LessonHud",
               "net/KLNetwork", "net/LessonPayload"]
    args = ["-proc:none", "-encoding", "UTF-8", "--release", "21", "-d", str(classes),
            "-sourcepath", "empty", "-classpath", cp, str(work / "KLHud.java")]
    args.extend(str(src / (s + ".java")) for s in sources)
    (work / "javac.txt").write_text("\n".join('"' + a.replace("\\", "/") + '"' for a in args), "utf8")
    subprocess.run(["javac", "@javac.txt"], cwd=work, check=True)
    # Keep the release sound registry with all its extra events.
    files = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")
             if p.name != "KLSounds.class"}

for img in (resources / "textures/gui/emblems").glob("*.png"):
    files["assets/katanaslendarias/textures/gui/emblems/" + img.name] = img.read_bytes()
with zipfile.ZipFile(base) as original:
    meta = "META-INF/neoforge.mods.toml"
    files[meta] = original.read(meta).replace(b'version="2.2.0"', b'version="2.2.1"').replace(
        b"12 armaduras", b"16 armaduras")
    for lang in ("pt_br", "en_us"):
        path = "assets/katanaslendarias/lang/" + lang + ".json"
        data = json.loads(original.read(path))
        new = json.loads((resources / "lang" / (lang + ".json")).read_text("utf8"))
        data.update({k: v for k, v in new.items() if "breakaway" in k
                     or k.startswith(("training.katanaslendarias.", "power.katanaslendarias."))
                     or k == "key.katanaslendarias.training"})
        files[path] = (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()
    with zipfile.ZipFile(dest, "w", zipfile.ZIP_DEFLATED, compresslevel=6) as jar:
        for name in original.namelist():
            jar.writestr(name, files.pop(name) if name in files else original.read(name))
        for name in sorted(files):
            jar.writestr(name, files[name])
print(dest)
