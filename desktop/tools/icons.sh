#!/usr/bin/env bash
# Rebuild libs/material-icons-min.jar from the icons the source actually uses.
# The full material-icons-extended jar is 36 MB; the subset is under half a MB.
# Run from anywhere: tools/icons.sh   (needs a build to have fetched the jar)
set -euo pipefail
cd "$(dirname "$0")/.."

JAR=$(find "$HOME/.gradle/caches" build -name "material-icons-extended-desktop-*.jar" 2>/dev/null | head -1)
if [ -z "$JAR" ]; then
  echo "material-icons-extended jar not found; run 'gradle createDistributable' once first"
  exit 1
fi

WORK="$(mktemp -d)"
python3 - "$JAR" "$WORK" <<'PY'
import glob, os, re, sys, zipfile
jar, work = sys.argv[1], sys.argv[2]
src = "".join(open(f).read() for f in glob.glob("src/**/*.kt", recursive=True))
pkgs = {"Default": "filled", "Filled": "filled", "Outlined": "outlined",
        "Rounded": "rounded", "Sharp": "sharp", "TwoTone": "twotone"}
refs = {(pkgs[m.group(1)], m.group(2)) for m in
        re.finditer(r'Icons\.(Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.([A-Za-z0-9_]+)', src)}
refs |= {("automirrored/" + pkgs[m.group(1)], m.group(2)) for m in
         re.finditer(r'Icons\.AutoMirrored\.(Filled|Outlined|Rounded|Sharp|TwoTone)\.([A-Za-z0-9_]+)', src)}

packed = 0
with zipfile.ZipFile(jar) as z:
    names = set(z.namelist())
    out = zipfile.ZipFile(os.path.join(work, "material-icons-min.jar"), "w", zipfile.ZIP_DEFLATED)
    for pkg, name in sorted(refs):
        path = "androidx/compose/material/icons/%s/%sKt.class" % (pkg, name)
        if path in names:
            out.writestr(path, z.read(path))
            packed += 1
    # Kotlin needs the module file, otherwise it cannot see top level icon properties.
    for n in names:
        if n.endswith(".kotlin_module") and "material-icons" in n:
            out.writestr(n, z.read(n))
    out.close()
print("packed %d icons of %d referenced" % (packed, len(refs)))
PY

mkdir -p libs
cp "$WORK/material-icons-min.jar" libs/material-icons-min.jar
ls -l libs/material-icons-min.jar
