#!/usr/bin/env python3
"""Generateur d'assets d'items PersonaCraft (textures 16x16 + modeles JSON).

Competence reutilisee depuis le toolkit procedural du mod T.O.R
(``outils/textures.py``) : rampes de couleur + ombrage automatique (biseau
haut/clair, bas/sombre) + formes dessinees par code, plutot que du pixel-art
fait a la main.

Usage :
    python gen_persona_item_textures.py [racine]
    # racine par defaut = src/client/resources/assets
    # ecrit  <racine>/personacraft/textures/item/<id>.png
    #        <racine>/personacraft/models/item/<id>.json
    #        <racine>/personacraft/icon.png            (icone du mod, 128x128)
    # apercu <racine>/personacraft/textures/_preview_items.png

Dependance : Pillow  (pip install pillow)
"""
import os
import sys
import json
from PIL import Image

IDS = ("phantom_mask", "velvet_sp_drop", "velvet_skill_card")


def H(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), c)


def from_rows(rows, ox=0, oy=0):
    return {(x + ox, y + oy)
            for y, r in enumerate(rows)
            for x, c in enumerate(r) if c == "#"}


def shade(im, mask, ramp):
    """Biseau : bord bas/est = sombre, bord haut/ouest = clair, interieur nuance."""
    for (x, y) in mask:
        if (x, y + 1) not in mask:
            c = ramp[0]
        elif (x, y - 1) not in mask:
            c = ramp[-1]
        elif (x + 1, y) not in mask or (x - 1, y) not in mask:
            c = ramp[1]
        else:
            c = ramp[2] if (x + y) % 2 else ramp[1]
        put(im, x, y, c)


def diamond(cx, cy, r):
    return {(x, y) for x in range(16) for y in range(16)
            if abs(x - cx) + abs(y - cy) <= r}


# ---- items ----------------------------------------------------------------

def phantom_mask():
    """Masque de voleur fantome : blanc bevel, trous d'yeux sombres, Crete rouge."""
    im = new()
    M = from_rows([
        "................",
        "................",
        "................",
        "....########....",
        "...##########...",
        "..############..",
        ".##############.",
        "################",
        "################",
        ".##############.",
        "..############..",
        "...##########...",
        "....########....",
        "................",
        "................",
        "................",
    ])
    shade(im, M, [H("2c2c36"), H("9aa0ad"), H("eef1f6"), H("ffffff")])
    for (x, y) in ((4, 7), (5, 7), (10, 7), (11, 7),
                   (4, 8), (5, 8), (10, 8), (11, 8)):
        put(im, x, y, H("130a18"))          # trous des yeux
    for (x, y) in ((7, 5), (8, 5), (7, 6), (8, 6)):
        put(im, x, y, H("d21f2b"))          # Crete rouge centrale
    return im


def velvet_sp_drop():
    """Goutte de SP (bleu Persona) : larme bevel + reflet clair."""
    im = new()
    M = from_rows([
        "................",
        ".......##.......",
        ".......##.......",
        "......####......",
        "......####......",
        ".....######.....",
        ".....######.....",
        "....########....",
        "....########....",
        "...##########...",
        "...##########...",
        "..############..",
        "..############..",
        "...##########...",
        "....########....",
        "......####......",
    ])
    shade(im, M, [H("0b2a6e"), H("1f63d8"), H("4fb0ff"), H("d8f2ff")])
    for (x, y) in ((6, 7), (6, 8), (6, 9), (5, 10)):
        put(im, x, y, H("eaffff"))          # reflet
    return im


def velvet_skill_card():
    """Carte de competence : cadre dore bevel, corps navy, embleme losange rouge."""
    im = new()
    rect = {(x, y) for x in range(2, 14) for y in range(2, 14)}
    for c in ((2, 2), (13, 2), (2, 13), (13, 13)):
        rect.discard(c)
    inner = {(x, y) for x in range(4, 12) for y in range(4, 12)}
    frame = rect - inner
    shade(im, frame, [H("7a4a00"), H("c8921c"), H("ffd964"), H("fff2c2")])
    for (x, y) in inner:
        put(im, x, y, H("1a2044") if (x + y) % 2 else H("141838"))
    for (x, y) in diamond(7.5, 7.5, 2):
        put(im, x, y, H("e0323f") if abs(x - 7.5) + abs(y - 7.5) < 2 else H("8f1620"))
    put(im, 6, 6, H("ffe08a"))
    return im


ITEMS = {
    "phantom_mask": phantom_mask,
    "velvet_sp_drop": velvet_sp_drop,
    "velvet_skill_card": velvet_skill_card,
}


def mod_icon():
    """Icone du mod (128x128) : masque Fantome centre sur fond velours, cadre dore."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    gold = [H("8a5300"), H("cc951f"), H("ffd964")]
    for y in range(16):
        for x in range(16):
            if 1 <= x <= 14 and 1 <= y <= 14:
                put(im, x, y, H("171334") if (x + y) % 2 else H("1e1947"))
    for x in range(16):
        put(im, x, 0, gold[1] if x % 2 else gold[0])
        put(im, x, 15, gold[0] if x % 2 else gold[1])
    for y in range(16):
        put(im, 0, y, gold[1] if y % 2 else gold[0])
        put(im, 15, y, gold[0] if y % 2 else gold[1])
    M = from_rows([
        "..########..",
        ".##########.",
        "############",
        "############",
        "############",
        ".##########.",
        "..########..",
    ], ox=2, oy=5)
    shade(im, M, [H("2c2c36"), H("9aa0ad"), H("eef1f6"), H("ffffff")])
    for (x, y) in ((5, 8), (6, 8), (9, 8), (10, 8)):
        put(im, x, y, H("130a18"))          # trous des yeux
    for (x, y) in ((7, 6), (8, 6)):
        put(im, x, y, H("d21f2b"))          # Crete rouge
    return im.resize((128, 128), Image.NEAREST)


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join("src", "client", "resources", "assets")
    item_tex = os.path.join(root, "personacraft", "textures", "item")
    item_mdl = os.path.join(root, "personacraft", "models", "item")
    os.makedirs(item_tex, exist_ok=True)
    os.makedirs(item_mdl, exist_ok=True)

    for name, fn in ITEMS.items():
        fn().save(os.path.join(item_tex, name + ".png"))
        model = {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": "personacraft:item/" + name},
        }
        with open(os.path.join(item_mdl, name + ".json"), "w", encoding="utf8") as f:
            json.dump(model, f, indent=2)
            f.write("\n")

    # apercu agrandi (x6) pour revue rapide
    scale, pad = 6, 8
    w = len(ITEMS) * (16 * scale + pad) + pad
    sheet = Image.new("RGBA", (w, 16 * scale + 2 * pad), (24, 22, 34, 255))
    for i, name in enumerate(ITEMS):
        big = ITEMS[name]().resize((16 * scale, 16 * scale), Image.NEAREST)
        sheet.alpha_composite(big, (pad + i * (16 * scale + pad), pad))
    sheet.convert("RGB").save(os.path.join(root, "personacraft", "textures", "_preview_items.png"))

    # icone du mod (fabric.mod.json : "icon": "assets/personacraft/icon.png")
    icon_path = os.path.join(root, "personacraft", "icon.png")
    mod_icon().save(icon_path)

    print("OK - %d textures -> %s" % (len(ITEMS), item_tex))
    print("OK - %d modeles  -> %s" % (len(ITEMS), item_mdl))
    print("OK - icone mod -> %s  (ajouter \"icon\": \"assets/personacraft/icon.png\" dans fabric.mod.json)" % icon_path)


if __name__ == "__main__":
    main()
