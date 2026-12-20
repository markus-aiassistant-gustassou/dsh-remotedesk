import collections
import os
import sys
import xml.etree.ElementTree as ET
import zipfile

APK = sys.argv[1]
JADX = sys.argv[2]
OUT = sys.argv[3]
NS = "{http://schemas.android.com/apk/res/android}"


def attr(el, name):
    return el.get(NS + name)


man = ET.parse(os.path.join(JADX, "resources/AndroidManifest.xml")).getroot()
app = man.find("application")

componentes = []
for tag in ("activity", "activity-alias", "service", "receiver", "provider"):
    for el in app.findall(tag):
        componentes.append((tag, attr(el, "name") or "", attr(el, "exported") or "(ausente)"))

permissoes = sorted({attr(el, "name") for el in man.findall("uses-permission") if attr(el, "name")})
features = sorted({attr(el, "name") for el in man.findall("uses-feature") if attr(el, "name")})
queries = man.find("queries")
query_pkgs = []
if queries is not None:
    for el in queries.findall("package"):
        query_pkgs.append(attr(el, "name") or "")

z = zipfile.ZipFile(APK)
dex = [(i.file_size, i.filename) for i in z.infolist() if i.filename.endswith(".dex")]
libs = collections.defaultdict(list)
for i in z.infolist():
    if i.filename.startswith("lib/") and i.filename.endswith(".so"):
        libs[i.filename.split("/")[1]].append((i.file_size, i.filename))

res_root = os.path.join(JADX, "resources", "res")
values_dirs = sorted(d for d in os.listdir(res_root) if d.startswith("values")) if os.path.isdir(res_root) else []
string_counts = {}
for d in values_dirs:
    f = os.path.join(res_root, d, "strings.xml")
    if os.path.isfile(f):
        try:
            root = ET.parse(f).getroot()
            string_counts[d] = sum(1 for _ in root.findall("string"))
        except Exception as e:
            string_counts[d] = f"erro {e}"

src_root = os.path.join(JADX, "sources", "com", "microsoft")
pacotes = {}
if os.path.isdir(src_root):
    for nome in sorted(os.listdir(src_root)):
        p = os.path.join(src_root, nome)
        if os.path.isdir(p):
            total = 0
            for _, _, files in os.walk(p):
                total += sum(1 for x in files if x.endswith(".java"))
            pacotes[nome] = total

erros = []
sources_root = os.path.join(JADX, "sources")
marcas = ("JADX ERROR", "Method not decompiled", "Code decompiled incorrectly", "Failed to decompile")
contagem_marcas = collections.Counter()
for root, _, files in os.walk(sources_root):
    for fn in files:
        if not fn.endswith(".java"):
            continue
        path = os.path.join(root, fn)
        try:
            txt = open(path, encoding="utf-8", errors="ignore").read()
        except OSError:
            continue
        achou = [m for m in marcas if m in txt]
        if achou:
            erros.append(os.path.relpath(path, sources_root))
            for m in achou:
                contagem_marcas[m] += 1

linhas = []
linhas.append("# Inventário gerado por script")
linhas.append("")
linhas.append(f"Pacote: `{man.get('package')}`")
linhas.append(f"Versão: `{attr(man, 'versionName')}`, código `{attr(man, 'versionCode')}`")
sdk = man.find("uses-sdk")
if sdk is not None:
    linhas.append(f"SDK mínimo: `{attr(sdk, 'minSdkVersion')}`. SDK alvo: `{attr(sdk, 'targetSdkVersion')}`.")
linhas.append(f"Classe de aplicação: `{attr(app, 'name')}`")
linhas.append("")
linhas.append(f"## Componentes declarados ({len(componentes)})")
linhas.append("")
cont = collections.Counter(t for t, _, _ in componentes)
for tag in ("activity", "activity-alias", "service", "receiver", "provider"):
    linhas.append(f"1. {tag}: {cont.get(tag, 0)}")
linhas.append("")
linhas.append("Exportados com valor literal verdadeiro:")
linhas.append("")
for tag, nome, exp in componentes:
    if exp == "true":
        linhas.append(f"1. {tag} `{nome}`")
linhas.append("")
linhas.append(f"## Permissões declaradas ({len(permissoes)})")
linhas.append("")
for p in permissoes:
    linhas.append(f"1. `{p}`")
linhas.append("")
linhas.append(f"## Recursos declarados ({len(features)})")
linhas.append("")
for f in features:
    linhas.append(f"1. `{f}`")
linhas.append("")
linhas.append("## Pacotes visíveis ao aplicativo")
linhas.append("")
for q in sorted(query_pkgs):
    linhas.append(f"1. `{q}`")
linhas.append("")
linhas.append("## Arquivos dex")
linhas.append("")
for size, name in sorted(dex, reverse=True):
    linhas.append(f"1. `{name}` com {size} bytes")
linhas.append("")
linhas.append("## Bibliotecas nativas por arquitetura")
linhas.append("")
for abi in sorted(libs):
    linhas.append(f"### {abi}")
    linhas.append("")
    for size, name in sorted(libs[abi], reverse=True):
        linhas.append(f"1. `{name}` com {size} bytes")
    linhas.append("")
linhas.append("## Pacotes de código na árvore descompilada")
linhas.append("")
for nome, total in sorted(pacotes.items(), key=lambda kv: -kv[1]):
    linhas.append(f"1. `com.microsoft.{nome}`: {total}")
linhas.append("")
linhas.append("## Textos por pasta de valores")
linhas.append("")
for d in values_dirs:
    linhas.append(f"1. `{d}`: {string_counts.get(d, 'sem strings.xml')}")
linhas.append("")
linhas.append("## Classes com problema na descompilação")
linhas.append("")
linhas.append(f"1. Arquivos Java com alguma marca de erro: {len(erros)}")
for m, c in contagem_marcas.most_common():
    linhas.append(f"1. Marca `{m}`: {c}")
linhas.append("")
linhas.append("Lista completa de arquivos com marca de erro:")
linhas.append("")
for e in sorted(erros):
    linhas.append(f"1. `{e}`")
linhas.append("")

open(OUT, "w", encoding="utf-8").write("\n".join(linhas))
print("componentes", len(componentes))
print("permissoes", len(permissoes))
print("pacotes", pacotes)
print("arquivos com erro", len(erros))
print("saida", OUT)
