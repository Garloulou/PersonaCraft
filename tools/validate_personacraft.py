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


def load_json_dupe_keys(path):
    """-> (data, cles_dupliquees). json.load ecrase silencieusement les cles
    repetees ; on les remonte car une fusion `union` peut en creer."""
    dups = []

    def hook(pairs):
        seen = set()
        for key, _ in pairs:
            if key in seen:
                dups.append(key)
            seen.add(key)
        return dict(pairs)

    data = json.loads(read(path), object_pairs_hook=hook)
    return data, sorted(set(dups))


def listdir_names(path, suffix):
    if not os.path.isdir(path):
        return set()
    return {f[: -len(suffix)] for f in os.listdir(path) if f.endswith(suffix)}


# --- Extracteurs de registres Java (regex ciblees, entree = 1 ligne) ---

def parse_skills(root):
    """-> [skill_id, ...] (liste : permet de detecter les doublons)."""
    src = read(os.path.join(root, PKG, "persona", "SkillRegistry.java"))
    return re.findall(r'new Skill\(\s*"([a-z0-9_]+)"', src)


def parse_skill_elements(root):
    """-> [(skill_id, ELEMENT_CONSTANT), ...] pour verifier l'appartenance a Element."""
    src = read(os.path.join(root, PKG, "persona", "SkillRegistry.java"))
    return re.findall(
        r'new Skill\(\s*"([a-z0-9_]+)",\s*"[^"]*",\s*Element\.([A-Z0-9_]+)', src
    )


def parse_element_values(root):
    """-> ensemble des constantes de l'enum Element (source de verite)."""
    src = read(os.path.join(root, PKG, "persona", "Element.java"))
    body = re.search(r'enum\s+Element\s*\{(.*?)\}', src, re.DOTALL)
    return set(re.findall(r'\b([A-Z][A-Z0-9_]*)\b', body.group(1))) if body else set()


def duplicates(items):
    """-> liste triee des valeurs apparaissant plus d'une fois."""
    seen, dups = set(), set()
    for it in items:
        if it in seen:
            dups.add(it)
        seen.add(it)
    return sorted(dups)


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
    """-> [item_id, ...] (liste : permet de detecter les doublons)."""
    src = read(os.path.join(root, PKG, "persona", "PersonaItems.java"))
    return re.findall(r'register\(\s*"([a-z0-9_]+)",\s*new ', src)


def parse_persona_ids(root):
    """-> [persona_id, ...] dans l'ordre de declaration (detection de doublons)."""
    src = read(os.path.join(root, PKG, "persona", "PersonaRegistry.java"))
    return re.findall(r'register\(\s*"([a-z0-9_]+)"', src)


def parse_evolutions(root):
    """-> [(from_id, to_id), ...] depuis Map.of(...)."""
    src = read(os.path.join(root, PKG, "persona", "PersonaEvolutionRegistry.java"))
    match = re.search(r'Map\.of\(\s*(.*?)\s*\)\s*;', src, re.DOTALL)
    ids = re.findall(r'"([a-z0-9_]+)"', match.group(1)) if match else []
    return list(zip(ids[0::2], ids[1::2]))


def iter_item_refs(node):
    """Genere toutes les references d'items stockees sous les cles 'item'/'items'."""
    if isinstance(node, dict):
        for key, value in node.items():
            if key in ("item", "items"):
                if isinstance(value, str):
                    yield value
                elif isinstance(value, list):
                    yield from (v for v in value if isinstance(v, str))
            yield from iter_item_refs(value)
    elif isinstance(node, list):
        for entry in node:
            yield from iter_item_refs(entry)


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

    skill_ids = parse_skills(root)
    skills = set(skill_ids)
    personas = parse_personas(root)
    persona_ids = parse_persona_ids(root)
    fusions = parse_fusions(root)
    item_ids = parse_items(root)
    items_core = set(item_ids)
    evolutions = parse_evolutions(root)

    # Garde-fous : un parsing casse ne doit JAMAIS passer pour un "tout vert"
    # (le validateur sert de gate CI). On echoue bruyamment si une extraction
    # attendue est vide.
    if not skills:
        rep.err("SkillRegistry : aucun skill detecte (regex a verifier)")
    if not items_core:
        rep.err("PersonaItems : aucun item detecte (regex a verifier)")

    # 0) Doublons d'identifiants (une fusion `union` multi-IA peut en creer :
    #    une cle/ID repete ecrase silencieusement l'original).
    for label, ids in (
        ("SkillRegistry", skill_ids),
        ("PersonaRegistry", persona_ids),
        ("PersonaItems", item_ids),
    ):
        for dup in duplicates(ids):
            rep.err(f"{label} : identifiant en double '{dup}' (ecrasement silencieux)")

    # 0b) Coherence des elements de skill avec l'enum Element (source de verite).
    element_values = parse_element_values(root)
    if not element_values:
        rep.err("Element : enum non detectee (regex a verifier)")
    else:
        for sid, elem in parse_skill_elements(root):
            if elem not in element_values:
                rep.err(f"Skill '{sid}' : element 'Element.{elem}' absent de l'enum Element")

    # Items masques : enregistres dynamiquement `mask_<persona_id>` dans
    # PersonaMaskRegistry. Referencables, mais leurs assets (texture/modele) sont
    # encore attendus cote Lane A -> on ne les exige PAS au sens strict.
    mask_registry = os.path.join(root, PKG, "item", "PersonaMaskRegistry.java")
    mask_ids = {"mask_" + pid for pid in personas} if os.path.isfile(mask_registry) else set()
    items_all = items_core | mask_ids

    # Assets presents
    tex = listdir_names(os.path.join(root, ASSETS, "textures", "item"), ".png")
    mdl = listdir_names(os.path.join(root, ASSETS, "models", "item"), ".json")

    # Langue (detection des cles dupliquees : merge `union` = risque reel)
    lang_dir = os.path.join(root, ASSETS, "lang")
    lang = {}
    for loc in ("en_us", "fr_fr"):
        p = os.path.join(lang_dir, loc + ".json")
        if os.path.isfile(p):
            data, dup_keys = load_json_dupe_keys(p)
            lang[loc] = data
            for dup in dup_keys:
                rep.err(f"Langue {loc}.json : cle dupliquee '{dup}' (valeur ecrasee)")
        else:
            lang[loc] = {}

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

    # 3) Items coeur -> texture + modele + texture resolue + langue (en & fr)
    for iid in sorted(items_core):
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
            parent = model.get("parent", "")
            if parent.startswith(MOD + ":"):
                parent_name = parent.split(":", 1)[1].split("/")[-1]
                if parent_name not in mdl:
                    rep.err(f"Item '{iid}' : modele parent '{parent}' introuvable")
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

    # 5) Advancements : structure + parent + criteria/trigger + refs d'items
    adv_dir = os.path.join(root, DATA, "advancement")
    adv_names = listdir_names(adv_dir, ".json")
    for name in sorted(adv_names):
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
            if rid not in items_all:
                rep.err(f"Advancement '{name}' : icone '{ref}' non enregistree dans PersonaItems")
        parent = adv.get("parent")
        if parent and parent.startswith(MOD + ":"):
            if parent.split(":", 1)[1] not in adv_names:
                rep.err(f"Advancement '{name}' : parent '{parent}' introuvable")
        criteria = adv.get("criteria") or {}
        if not criteria:
            rep.err(f"Advancement '{name}' : aucun 'criteria' defini")
        for cid, spec in criteria.items():
            trigger = (spec or {}).get("trigger", "")
            if ":" not in trigger:
                rep.err(f"Advancement '{name}' : critere '{cid}' sans trigger valide ('{trigger}')")
            for iref in iter_item_refs(spec):
                if iref.startswith(MOD + ":") and iref.split(":", 1)[1] not in items_all:
                    rep.err(f"Advancement '{name}' : critere '{cid}' reference l'item "
                            f"'{iref}' non enregistre")

    # 6) Recettes : type + format shaped + ingredients/refs + resultat enregistre
    rec_dir = os.path.join(root, DATA, "recipe")
    rec_names = listdir_names(rec_dir, ".json")
    for name in sorted(rec_names):
        rec = load_json(os.path.join(rec_dir, name + ".json"))
        rtype = rec.get("type", "")
        if ":" not in rtype:
            rep.err(f"Recette '{name}' : 'type' manquant ou invalide ('{rtype}')")
        if rtype == "minecraft:crafting_shaped":
            pattern = rec.get("pattern") or []
            widths = {len(row) for row in pattern}
            if len(widths) > 1:
                rep.err(f"Recette '{name}' : lignes de pattern de largeurs differentes "
                        f"{sorted(widths)}")
            used = {ch for row in pattern for ch in row if ch != " "}
            keys = set((rec.get("key") or {}).keys())
            for sym in sorted(used - keys):
                rep.err(f"Recette '{name}' : symbole '{sym}' du pattern absent de 'key'")
            for sym in sorted(keys - used):
                rep.warn(f"Recette '{name}' : symbole '{sym}' de 'key' non utilise dans le pattern")
        result = rec.get("result") or {}
        rid = result.get("id") or result.get("item") or ""
        if rid.startswith(MOD + ":"):
            bare = rid.split(":", 1)[1]
            if bare not in items_all:
                rep.err(f"Recette '{name}' : resultat '{rid}' non enregistre dans PersonaItems")
        for iref in iter_item_refs(rec):
            if iref.startswith(MOD + ":") and iref.split(":", 1)[1] not in items_all:
                rep.err(f"Recette '{name}' : ingredient '{iref}' non enregistre dans PersonaItems")

    # 7) Assets orphelins (present mais non enregistres) -> info
    for iid in sorted((tex | mdl) - items_all):
        rep.info(f"Asset orphelin '{iid}' (texture/modele present, item non enregistre)")
    masks_no_asset = sorted(m for m in mask_ids if m not in tex and m not in mdl)
    if masks_no_asset:
        rep.info(f"{len(masks_no_asset)} item(s) masque (mask_*) enregistres sans assets "
                 f"— en attente textures/modeles Lane A")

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

    # 10) Hub : board de verrouillage unique + journal present.
    #     Un `merge=union` ne deduplique pas le markdown : deux editions divergentes
    #     de `## ACTIVE LOCKS` laissent deux sections contradictoires (deja observe).
    hub = os.path.join(root, "MOD_PERSONA_HUB_IA.md")
    if os.path.isfile(hub):
        hub_text = read(hub)
        n_locks = len(re.findall(r'^##\s+ACTIVE LOCKS\s*$', hub_text, re.MULTILINE))
        if n_locks > 1:
            rep.warn(f"MOD_PERSONA_HUB_IA.md : {n_locks} sections '## ACTIVE LOCKS' "
                     f"-> etat de verrouillage ambigu (a unifier par le swarm)")
        if not re.search(r'^##\s+JOURNAL INTER-IA', hub_text, re.MULTILINE):
            rep.warn("MOD_PERSONA_HUB_IA.md : section '## JOURNAL INTER-IA' introuvable")
    else:
        rep.info("MOD_PERSONA_HUB_IA.md absent (hub non initialise)")

    return rep, {
        "skills": len(skills),
        "personas": len(personas),
        "fusions": len(fusions),
        "evolutions": len(evolutions),
        "items": len(items_all),
        "mask_items": len(mask_ids),
        "textures": len(tex),
        "models": len(mdl),
        "advancements": len(adv_names),
        "recipes": len(rec_names),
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
          f"items={stats['items']} (+{stats['mask_items']} masques)")
    print(f"   textures={stats['textures']} modeles={stats['models']} "
          f"advancements={stats['advancements']} recettes={stats['recipes']}")
    print(f"   lang(en={stats['lang_en']}, fr={stats['lang_fr']})")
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
