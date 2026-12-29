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
STAMP = re.compile(r'(\d{4})-(\d{2})-(\d{2})(?:\s*~?\s*(\d{1,2}):(\d{2}))?')


def parse_stamp(stamp):
    """-> tuple comparable (y, m, d, hh, mm), ou None si non reconnu.
    Les entrees sans heure (date seule) prennent minuit."""
    m = STAMP.search(stamp)
    if not m:
        return None
    hh = int(m.group(4)) if m.group(4) else 0
    mm = int(m.group(5)) if m.group(5) else 0
    return (int(m.group(1)), int(m.group(2)), int(m.group(3)), hh, mm)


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

    # Chronologie : le hub est fusionne en `union`, l'ordre du FICHIER n'est donc pas
    # forcement chronologique. On trie par horodatage pour l'affichage (les entrees
    # sans horodatage lisible restent en fin).
    def sort_key(item):
        idx, entry = item
        ts = parse_stamp(entry["stamp"])
        return (ts is None, ts or (0, 0, 0, 0, 0), idx)

    chronological = [e for _, e in sorted(enumerate(journal), key=sort_key)]
    stamps = [t for t in (parse_stamp(e["stamp"]) for e in journal) if t is not None]
    non_monotone = sum(1 for a, b in zip(stamps, stamps[1:]) if b < a)
    if non_monotone:
        warnings.append(
            f"Journal : {non_monotone} entree(s) hors sequence (merge `union` ou "
            f"insertion hors append-only) -> derniers messages affiches par horodatage.")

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

    print(f"JOURNAL : {len(journal)} messages (affichage des {min(args.last, len(journal))} "
          f"plus recents, par horodatage)")
    for entry in chronological[-args.last:]:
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
