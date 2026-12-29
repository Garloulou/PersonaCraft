#!/usr/bin/env python3
"""Generateur de langue PersonaCraft (en_us + fr_fr) et localisation des advancements.

Competence portee depuis le toolkit T.O.R (`K:/mod modpack mc/outils/donnees_mod.py`) :
tables `id -> (en, fr)` + helper `put()` + dump JSON en `ensure_ascii=False`.

Probleme resolu : les advancements du mod utilisent des titres/descriptions **litteraux
anglais** (donc non localises). Ce script :
  1. ajoute les cles `advancement.personacraft.<id>.{title,description}` dans en_us/fr_fr ;
  2. reecrit chaque advancement pour utiliser `{"translate": "<cle>"}`.

Sortie NON destructive par defaut : staging dans `tools/generated/` (hors-lane).
Utiliser `--apply` pour ecrire dans les vraies sources
(`src/client/resources/.../lang` = Lane A, `src/main/resources/data/.../advancement` = Lane B).
"""
import json
import os
import sys

NS = "personacraft"
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CLIENT_LANG = os.path.join(ROOT, "src", "client", "resources", "assets", NS, "lang")
MAIN_ADV = os.path.join(ROOT, "src", "main", "resources", "data", NS, "advancement")
STAGE = os.path.join(ROOT, "tools", "generated", NS)

# id -> (titre en, titre fr, description en, description fr)
ADVANCEMENTS = {
    "root": (
        "PersonaCraft: The Velvet Room",
        "PersonaCraft : La Chambre de Velours",
        "Awaken your inner Persona and face the Shadows",
        "Éveille ton Persona intérieur et affronte les Ombres",
    ),
    "phantom_mask": (
        "Thou Art I...",
        "Tu es moi...",
        "Obtain a Phantom Mask to awaken your Persona",
        "Obtiens un Masque Fantôme pour éveiller ton Persona",
    ),
    "velvet_drop": (
        "Velvet Sustenance",
        "Subsistance de Velours",
        "Obtain a Velvet SP Drop from Shadows or crafting",
        "Obtiens une Goutte SP Velvet en battant des Ombres ou par craft",
    ),
    "skill_card": (
        "Arcana Inscription",
        "Inscription d'Arcane",
        "Obtain a Velvet Skill Card to empower your Persona",
        "Obtiens une Carte Skill Velvet pour renforcer ton Persona",
    ),
    "velvet_key": (
        "Velvet Invitation",
        "Invitation de Velours",
        "Craft a Velvet Key to open a Velvet Challenge Trial",
        "Fabrique une Clé Velvet pour ouvrir une Épreuve du Velvet",
    ),
}


def load(path):
    with open(path, encoding="utf8") as f:
        return json.load(f)


def dump(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def main():
    apply_changes = "--apply" in sys.argv
    en = load(os.path.join(CLIENT_LANG, "en_us.json"))
    fr = load(os.path.join(CLIENT_LANG, "fr_fr.json"))

    def put(key, en_text, fr_text):
        en[key] = en_text
        fr[key] = fr_text

    for aid, (t_en, t_fr, d_en, d_fr) in ADVANCEMENTS.items():
        put(f"advancement.{NS}.{aid}.title", t_en, t_fr)
        put(f"advancement.{NS}.{aid}.description", d_en, d_fr)

    if apply_changes:
        dump(os.path.join(CLIENT_LANG, "en_us.json"), en)
        dump(os.path.join(CLIENT_LANG, "fr_fr.json"), fr)
        adv_out = MAIN_ADV
    else:
        dump(os.path.join(STAGE, "lang", "en_us.json"), en)
        dump(os.path.join(STAGE, "lang", "fr_fr.json"), fr)
        adv_out = os.path.join(STAGE, "advancement")

    localized = 0
    for aid in ADVANCEMENTS:
        src = os.path.join(MAIN_ADV, aid + ".json")
        if not os.path.exists(src):
            continue
        data = load(src)
        display = data.get("display", {})
        display["title"] = {"translate": f"advancement.{NS}.{aid}.title"}
        display["description"] = {"translate": f"advancement.{NS}.{aid}.description"}
        data["display"] = display
        dump(os.path.join(adv_out, aid + ".json"), data)
        localized += 1

    desync = sorted(set(en) ^ set(fr))
    mode = "APPLY (src/)" if apply_changes else f"STAGING ({os.path.relpath(STAGE, ROOT)})"
    print(
        f"OK - {mode} : {localized} advancements localises, en={len(en)} fr={len(fr)} "
        f"cles, desync={desync if desync else 'aucune'}"
    )


if __name__ == "__main__":
    main()
