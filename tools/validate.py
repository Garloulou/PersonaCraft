#!/usr/bin/env python3
"""Contrôle de cohérence entre Personas.java, assets, langues et données. Code 1 si une erreur est trouvée."""
import json, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "garlou", "personacraft")
ASSETS = os.path.join(ROOT, "src", "client", "resources", "assets", "personacraft")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "personacraft")
errors = []


def need(ok, message):
    if not ok:
        errors.append(message)


def read(*path):
    with open(os.path.join(*path), encoding="utf-8") as f:
        return f.read()


def asset(*path):
    need(os.path.isfile(os.path.join(ASSETS, *path)), "asset manquant : " + "/".join(path))


src = read(JAVA, "persona", "Personas.java")
items_src = read(JAVA, "registry", "ModItems.java")
skills = re.findall(r'^\t\tskill\("(\w+)"', src, re.M)
personas = re.findall(r'^\t\tpersona\("(\w+)"', src, re.M)
fusions = re.findall(r'new Fusion\("(\w+)", "(\w+)", "(\w+)"', src)
items = re.findall(r'register\("(\w+)", new ', items_src) + ["mask_" + p for p in personas]
eggs = [e + "_spawn_egg" for e in re.findall(r'^\t\tegg\("(\w+)"', items_src, re.M)]
need(skills and personas and fusions and items and eggs, "extraction vide : adapter les expressions de validate.py")

langs = {l: json.loads(read(ASSETS, "lang", l + ".json")) for l in ("fr_fr", "en_us")}
need(langs["fr_fr"].keys() == langs["en_us"].keys(), "clés différentes entre fr_fr et en_us : "
     + str(langs["fr_fr"].keys() ^ langs["en_us"].keys()))
keys = [f"skill.personacraft.{s}" for s in skills] + [f"item.personacraft.{i}" for i in items + eggs]
for p in personas:
    keys += [f"persona.personacraft.{p}", f"hint.personacraft.{p}"]
    asset("geo", p + ".json")
    asset("textures", "entity", p + ".png")
    asset("textures", "entity", p + "_glow.png")
for i in items:
    asset("models", "item", i + ".json")
    asset("textures", "item", i + ".png")
    if not i.startswith("mask_"):
        keys.append(f"item.personacraft.{i}.tooltip")
for e in eggs:
    asset("models", "item", e + ".json")
for f in fusions:
    for p in f:
        need(p in personas, "fusion : double inconnu " + p)

for folder, _, files in os.walk(DATA):
    for name in files:
        text = read(folder, name)
        try:
            json.loads(text)
        except ValueError as e:
            errors.append(f"{name} : JSON invalide ({e})")
        keys += re.findall(r'"translate": "([^"]+)"', text)
        if "advancement" not in folder:
            for ref in re.findall(r'"personacraft:(\w+)"', text):
                need(ref in items, f"{name} : objet inconnu {ref}")
for key in keys:
    need(key in langs["fr_fr"], "traduction manquante : " + key)

print("\n".join("ERREUR " + e for e in errors) or f"OK : {len(personas)} doubles, {len(skills)} skills, {len(items)} objets, {len(langs['fr_fr'])} textes")
sys.exit(bool(errors))
