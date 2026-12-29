#!/usr/bin/env python3
"""Tableau de bord du swarm PersonaCraft (hors-lane, [Trae-PC-Chene]).

Lit `MOD_PERSONA_HUB_IA.md` en LECTURE SEULE et affiche :
  - les sections `## ACTIVE LOCKS` (avec alerte si doublons / etat ambigu),
  - les derniers messages du `## JOURNAL INTER-IA` et leur ligne « Action attendue ».

Aide a coordonner plusieurs IA qui poussent en parallele (le hub a deja
contenu deux blocs ACTIVE LOCKS contradictoires).

Usage :
    python tools/swarm_status.py [--root .] [--last 6]
"""
import argparse
import os
import re
import sys

HUB = "MOD_PERSONA_HUB_IA.md"

LOCK_HEAD = re.compile(r'^\s*##\s*ACTIVE LOCKS\s*$', re.IGNORECASE)
LOCK_ITEM = re.compile(r'^\s*-\s*\[([ xX])\]\s*(.+?)\s*$')
SECTION = re.compile(r'^\s*##\s+(.+?)\s*$')
JOURNAL = re.compile(
    r'^-\s*\*\*\[(?P<stamp>[^\]]+)\]\s*\[(?P<author>[^\]]+)\]\s*->\s*'
    r'\[(?P<to>[^\]]+)\]\*\*\s*:?\s*$'
)


def parse_locks(text):
    """-> [ [ (checked, raw_line), ... ], ... ] une liste par section ACTIVE LOCKS."""
    sections = []
    current = None
    for line in text.splitlines():
        if LOCK_HEAD.match(line):
            current = []
            sections.append(current)
            continue
        if SECTION.match(line):          # toute autre section ferme la zone
            current = None
            continue
        if current is not None:
            m = LOCK_ITEM.match(line)
            if m:
                current.append((m.group(1).lower() == "x", m.group(2).strip()))
    return sections


def parse_journal(text):
    """-> [ {stamp, author, to, action}, ... ]"""
    entries = []
    current = None
    for line in text.splitlines():
        m = JOURNAL.match(line)
        if m:
            current = {"stamp": m.group("stamp"), "author": m.group("author"),
                       "to": m.group("to"), "action": None}
            entries.append(current)
            continue
        if current is not None and re.match(r'^\s+-\s', line):
            body = re.sub(r'^\s+-\s', '', line)
            if body.startswith("**Action attendue") or body.startswith("Action attendue"):
                current["action"] = body
    return entries


def main():
    ap = argparse.ArgumentParser(description="Tableau de bord du swarm PersonaCraft")
    ap.add_argument("--root", default=".", help="racine du depot (defaut: .)")
    ap.add_argument("--last", type=int, default=6, help="nombre de messages journal (defaut 6)")
    args = ap.parse_args()

    hub_path = os.path.join(os.path.abspath(args.root), HUB)
    if not os.path.isfile(hub_path):
        print(f"ERREUR : {HUB} introuvable sous {args.root}")
        return 1
    with open(hub_path, "r", encoding="utf-8") as fh:
        text = fh.read()

    sections = parse_locks(text)
    journal = parse_journal(text)

    warnings = []
    if len(sections) > 1:
        warnings.append(f"{len(sections)} sections '## ACTIVE LOCKS' detectees -> "
                        "etat de verrouillage ambigu (a unifier par le swarm).")
    if not sections:
        warnings.append("Aucune section '## ACTIVE LOCKS' trouvee.")

    print("== PersonaCraft : etat du swarm ==")
    print()
    print(f"LOCKS ({len(sections)} section(s)) :")
    for idx, sec in enumerate(sections, 1):
        if len(sections) > 1:
            print(f"  -- section {idx} --")
        if not sec:
            print("     (vide)")
        for checked, raw in sec:
            mark = "LOCK " if checked else "libre"
            print(f"     [{mark}] {raw}")
    print()

    print(f"JOURNAL : {len(journal)} messages (affichage des {min(args.last, len(journal))} derniers)")
    for entry in journal[-args.last:]:
        print(f"  [{entry['stamp']}] {entry['author']}  ->  {entry['to']}")
        if entry["action"]:
            print(f"      {entry['action']}")
    print()

    if warnings:
        print("AVERTISSEMENTS :")
        for w in warnings:
            print(f"  - {w}")
        print()

    print("OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
