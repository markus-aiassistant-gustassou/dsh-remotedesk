import collections
import sys
import zipfile

path = sys.argv[1]
z = zipfile.ZipFile(path)
exts = collections.Counter()
abis = collections.Counter()
dex = []
libs = []
assets = 0
for info in z.infolist():
    name = info.filename
    if "." in name.rsplit("/", 1)[-1]:
        ext = "." + name.rsplit(".", 1)[-1].lower()
    else:
        ext = "(sem extensao)"
    exts[ext] += 1
    if name.startswith("lib/"):
        parts = name.split("/")
        if len(parts) >= 3:
            abis[parts[1]] += 1
        if name.endswith(".so"):
            libs.append((info.file_size, name))
    if name.endswith(".dex"):
        dex.append((info.file_size, name))
    if name.startswith("assets/"):
        assets += 1
print("total entradas", len(z.infolist()))
print("dex", dex)
print("assets entradas", assets)
print("abis entradas lib", dict(abis))
print("extensoes mais comuns", exts.most_common(15))
print("maiores .so")
for size, name in sorted(libs, reverse=True)[:15]:
    print(size, name)
