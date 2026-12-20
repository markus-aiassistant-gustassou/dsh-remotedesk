import os
import sys
import zipfile

apk = sys.argv[1]
out = sys.argv[2]
z = zipfile.ZipFile(apk)
for info in z.infolist():
    if info.filename.startswith("lib/") and info.filename.endswith(".so"):
        dest = os.path.join(out, info.filename[len("lib/"):])
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        with open(dest, "wb") as f:
            f.write(z.read(info.filename))
        print(info.file_size, dest)
print("ok")
