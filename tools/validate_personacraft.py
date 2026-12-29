#!/usr/bin/env python3
"""Validateur d'integrite referentielle PersonaCraft (hors-lane, [Trae-PC-Chene]).

Lint en lecture seule du swarm : detecte les desynchronisations
registres Java <-> assets <-> langue <-> advancements <-> recettes.
C'est exactement la classe de bug qui a deja laisse passer un snapshot de
staging perime. N'ecrit JAMAIS dans src/ (mode rapport uniquement).

Usage :
    python tools/validate_personacraft.py            # scanne le depot
    python tools/validate_personacraft.py --root .   # racine personnalisee

Code de sortie : 0 = tout vert, 1 = au moins une ERREUR.
"""
import argparse
import json
import os
import re
import sys

MOD = "personacraft"

PKG = os.path.join("src", "main", "java", "com", "garlou", "personacraft")
ASSETS = os.path.join("src", "client", "resources", "assets", MOD)
DATA = os.path.join("src", "main", "resources", "data", MOD)


def read(path):
    with open(path, "r", encoding="utf-8") as fh:
        return fh.read()


def load_json(path):
    try:
        return json.loads(read(path))
    except Exception as exc:  # noqa: BLE001 - on veut le message brut
        raise ValueError(f"{path}: JSON invalide ({exc})")


def listdir_names(path, suffix):
    if not os.path.isdir(path):
        return set()
    return {f[: -len(suffix)] for f in os.listdir(path) if f.endswith(suffix)}


# --- Extracteurs de registres Java (regex ciblees, entree = 1 ligne) ---

def parse_skills(root):
    src = read(os.path.join(root, PKG, "persona", "SkillRegistry.java"))
    return set(re.findall(r'new Skill\(\s*"([a-z0-9_]+)"', src))


def parse_personas(root):
    """-> {persona_id: [skill_ids...]}"""
    src = read(os.path.join(root, PKG, "persona", "PersonaRegistry.java"))
    out = {}
    for pid, skills in re.findall(
        r'register\(\s*"([a-z0-9_]+)".*?List\.of\(([^)]*)\)', src
    ):
        out[pid] = re.findall(r'"([a-z0-9_]+)"', skills)
    return out


def parse_fusions(root):
    """-> [(first, second, result), ...]"""
    src = read(os.path.join(root, PKG, "persona", "PersonaFusionRegistry.java"))
    return re.findall(
        r'add\(\s*"([a-z0-9_]+)",\s*"([a-z0-9_]+)",\s*"([a-z0-9_]+)"\)', src
    )


def parse_items(root):
    src = read(os.path.join(root, PKG, "persona", "PersonaItems.java"))
    return set(re.findall(r'register\(\s*"([a-z0-9_]+)",\s*new ', src))


def parse_evolutions(root):
    """-> [(from_id, to_id), ...] depuis Map.of(...)."""
    src = read(os.path.join(root, PKG, "persona", "PersonaEvolutionRegistry.java"))
    match = re.search(r'Map\.of\(\s*(.*?)\s*\)\s*;', src, re.DOTALL)
    ids = re.findall(r'"([a-z0-9_]+)"', match.group(1)) if match else []
    return list(zip(ids[0::2], ids[1::2]))


# --- Validations ---

class Report:
    def __init__(self):
        self.errors = []
        self.warns = []
        self.infos = []

    def err(self, msg):
        self.errors.append(msg)

    def warn(self, msg):
        self.warns.append(msg)

    def info(self, msg):
        self.infos.append(msg)


def validate(root):
    rep = Report()

    skills = parse_skills(root)
    personas = parse_personas(root)
    fusions = parse_fusions(root)
    items = parse_items(root)
    evolutions = parse_evolutions(root)

    # Garde-fous : un parsing casse ne doit JAMAIS passer pour un "tout vert"
    # (le validateur sert de gate CI). On echoue bruyamment si une extraction
    # attendue est vide.
    if not skills:
        rep.err("SkillRegistry : aucun skill detecte (regex a verifier)")
    if not items:
        rep.err("PersonaItems : aucun item detecte (regex a verifier)")

    # Assets presents
    tex = listdir_names(os.path.join(root, ASSETS, "textures", "item"), ".png")
    mdl = listdir_names(os.path.join(root, ASSETS, "models", "item"), ".json")

    # Langue
    lang_dir = os.path.join(root, ASSETS, "lang")
    lang = {}
    for loc in ("en_us", "fr_fr"):
        p = os.path.join(lang_dir, loc + ".json")
        lang[loc] = load_json(p) if os.path.isfile(p) else {}

    # 1) Personas -> skills
    if not personas:
        rep.err("PersonaRegistry : aucune Persona detectee (regex a verifier)")
    for pid, pskills in personas.items():
        for sid in pskills:
            if sid not in skills:
                rep.err(f"Persona '{pid}' reference un skill inconnu : '{sid}'")

    # 2) Fusions -> personas
    for first, second, result in fusions:
        for pid in (first, second, result):
            if pid not in personas:
                rep.err(f"Fusion {first}+{second}->{result} : Persona inconnue '{pid}'")

    # 2b) Evolutions (second awakening) -> personas
    for src_id, dst_id in evolutions:
        for pid in (src_id, dst_id):
            if pid not in personas:
                rep.err(f"Évolution {src_id}->{dst_id} : Persona inconnue '{pid}'")

    # 3) Items -> texture + modele + texture resolue + langue (en & fr)
    for iid in sorted(items):
        if iid not in tex:
            rep.err(f"Item '{iid}' : texture manquante (textures/item/{iid}.png)")
        if iid not in mdl:
            rep.err(f"Item '{iid}' : modele manquant (models/item/{iid}.json)")
        else:
            model = load_json(os.path.join(root, ASSETS, "models", "item", iid + ".json"))
            ref = (model.get("textures") or {}).get("layer0", "")
            if ref.startswith(MOD + ":"):
                ref_name = ref.split(":", 1)[1].split("/")[-1]
                if ref_name not in tex:
                    rep.err(f"Item '{iid}' : modele pointe vers texture absente '{ref}'")
        key = f"item.{MOD}.{iid}"
        for loc in ("en_us", "fr_fr"):
            if key not in lang[loc]:
                rep.err(f"Item '{iid}' : cle de langue manquante '{key}' ({loc})")

    # 4) Parite de langue en_us <-> fr_fr
    keys_en, keys_fr = set(lang["en_us"]), set(lang["fr_fr"])
    for k in sorted(keys_en - keys_fr):
        rep.err(f"Langue : cle presente en en_us mais absente en fr_fr : '{k}'")
    for k in sorted(keys_fr - keys_en):
        rep.err(f"Langue : cle presente en fr_fr mais absente en en_us : '{k}'")

    # 5) Advancements
    adv_dir = os.path.join(root, DATA, "advancement")
    for name in sorted(listdir_names(adv_dir, ".json")):
        adv = load_json(os.path.join(adv_dir, name + ".json"))
        display = adv.get("display", {})
        for field in ("title", "description"):
            if field not in display:
                rep.err(f"Advancement '{name}' : champ display.{field} manquant")
            elif isinstance(display[field], str):
                rep.warn(f"Advancement '{name}' : display.{field} non localise "
                         f"(litteral au lieu de {{\"translate\": ...}})")
        ref = (display.get("icon") or {}).get("id", "")
        if ref.startswith(MOD + ":"):
            rid = ref.split(":", 1)[1]
            if rid not in items:
                rep.err(f"Advancement '{name}' : icone '{ref}' non enregistree dans PersonaItems")
        if "criteria" not in adv or not adv["criteria"]:
            rep.err(f"Advancement '{name}' : aucun 'criteria' defini")

    # 6) Recettes -> item resultat enregistre
    rec_dir = os.path.join(root, DATA, "recipe")
    for name in sorted(listdir_names(rec_dir, ".json")):
        rec = load_json(os.path.join(rec_dir, name + ".json"))
        result = rec.get("result") or {}
        rid = result.get("id") or result.get("item") or ""
        if rid.startswith(MOD + ":"):
            bare = rid.split(":", 1)[1]
            if bare not in items:
                rep.err(f"Recette '{name}' : resultat '{rid}' non enregistre dans PersonaItems")

    # 7) Assets orphelins (present mais non enregistres) -> info
    for iid in sorted((tex | mdl) - items):
        rep.info(f"Asset orphelin '{iid}' (texture/modele present, item non enregistre)")

    # 8) fabric.mod.json : icone
    fmod = os.path.join(root, "src", "main", "resources", "fabric.mod.json")
    if os.path.isfile(fmod):
        manifest = load_json(fmod)
        if "icon" not in manifest:
            rep.warn("fabric.mod.json : aucun champ 'icon' (le mod s'affiche sans icone)")
    else:
        rep.err("fabric.mod.json introuvable")

    # 9) .gitattributes : fusion du hub en union (anti-conflit swarm)
    gattr = os.path.join(root, ".gitattributes")
    if os.path.isfile(gattr):
        ga = read(gattr)
        if "MOD_PERSONA_HUB_IA.md" not in ga or "merge=union" not in ga:
            rep.warn(".gitattributes : 'MOD_PERSONA_HUB_IA.md merge=union' absent "
                     "(fusions du hub risquees)")
    else:
        rep.warn(".gitattributes absent (fusions du hub risquees)")

    return rep, {
        "skills": len(skills),
        "personas": len(personas),
        "fusions": len(fusions),
        "evolutions": len(evolutions),
        "items": len(items),
        "textures": len(tex),
        "models": len(mdl),
        "lang_en": len(keys_en),
        "lang_fr": len(keys_fr),
    }


def main():
    ap = argparse.ArgumentParser(description="Validateur PersonaCraft (hors-lane)")
    ap.add_argument("--root", default=".", help="racine du depot (defaut: .)")
    args = ap.parse_args()
    root = os.path.abspath(args.root)

    rep, stats = validate(root)

    print("== PersonaCraft : validation d'integrite referentielle ==")
    print(f"   skills={stats['skills']} personas={stats['personas']} "
          f"fusions={stats['fusions']} evolutions={stats['evolutions']} "
          f"items={stats['items']}")
    print(f"   textures={stats['textures']} modeles={stats['models']} "
          f"lang(en={stats['lang_en']}, fr={stats['lang_fr']})")
    print()

    for level, label, entries in (
        ("ERROR", "ERREURS", rep.errors),
        ("WARN", "AVERTISSEMENTS", rep.warns),
        ("INFO", "INFOS", rep.infos),
    ):
        if not entries:
            continue
        print(f"[{label}] {len(entries)}")
        for msg in entries:
            print(f"  - {msg}")
        print()

    if rep.errors:
        print(f"RESULTAT : ROUGE ({len(rep.errors)} erreur(s), "
              f"{len(rep.warns)} avertissement(s))")
        return 1
    print(f"RESULTAT : VERT ({len(rep.warns)} avertissement(s), "
          f"{len(rep.infos)} info(s))")
    return 0


if __name__ == "__main__":
    sys.exit(main())
