import json, os, sys, urllib.request, urllib.parse

OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)

SLUGS = [
    "fabric-api", "modmenu", "embeddium", "lithium", "modernfix",
    "ferrite-core", "immediatelyfast", "memoryleakfix", "iris",
    "entityculling", "jei", "mouse-tweaks", "jade", "appleskin",
    "spark", "not-enough-crashes", "dynamic-fps", "reeses-sodium-options",
]

def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "personacraft-pack/1.0"})
    return json.load(urllib.request.urlopen(req, timeout=30))

for slug in SLUGS:
    q = urllib.parse.quote('["1.21.1"]')
    ql = urllib.parse.quote('["fabric"]')
    url = f"https://api.modrinth.com/v2/project/{slug}/version?game_versions={q}&loaders={ql}"
    try:
        versions = get(url)
    except Exception as e:
        print(f"{slug}: API ERROR {e}")
        continue
    if not versions:
        print(f"{slug}: NO fabric 1.21.1 version")
        continue
    v = versions[0]
    files = [f for f in v["files"] if f["filename"].endswith(".jar") and "sources" not in f["filename"]]
    if not files:
        print(f"{slug}: no jar in {v['name']}")
        continue
    f = files[0]
    dest = os.path.join(OUT, f["filename"])
    if not os.path.exists(dest):
        urllib.request.urlretrieve(f["url"], dest)
    print(f"{slug}: {f['filename']}  ({v['name']})")
