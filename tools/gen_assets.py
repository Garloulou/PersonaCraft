#!/usr/bin/env python3
"""Génère les designs 3D (geo JSON + textures) et les icônes d'items. Python pur, sans dépendance.

    python tools/gen_assets.py

Chaque créature est une liste de pièces (parts) contenant des cubes, en unités Minecraft
(16 = 1 bloc, Y vers le bas, sol à y=24, face avant = -Z). Les UV sont calculés tout seuls.
Noms de pièces animés par ActorModel : head, body, arm_r, arm_l, leg_r, leg_l, halo, crest, tail, core.
Modifier un design = modifier ce fichier puis relancer le script. Ne pas éditer les PNG à la main.
"""
import json, os, random, struct, zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src", "client", "resources", "assets", "personacraft")
TEX = 128


def png(path, w, h, px):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = b"".join(b"\0" + b"".join(bytes(px[y * w + x]) for x in range(w)) for y in range(h))
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def rgb(h, a=255):
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (c[3],)


def cube(frm, size, col, faces=None, glow=False, style="plain", inflate=0):
    """faces: {'front': [lignes de caractères de palette]} ; style: plain|metal|crystal|cloth|ragged."""
    return dict(frm=frm, size=size, col=col, faces=faces or {}, glow=glow, style=style, inflate=inflate)


def part(name, pivot, cubes, rot=(0, 0, 0), parent=None):
    return dict(name=name, pivot=pivot, cubes=cubes, rot=rot, parent=parent)


class Packer:
    def __init__(self):
        self.x = self.y = self.row = 0

    def place(self, w, h):
        if self.x + w > TEX:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        if self.y + h > TEX:
            raise SystemExit("Texture pleine : augmenter TEX")
        pos = (self.x, self.y)
        self.x += w
        self.row = max(self.row, h)
        return pos


def build(name, pal, parts):
    rnd = random.Random(name)
    base = [(0, 0, 0, 0)] * (TEX * TEX)
    glow = [(0, 0, 0, 0)] * (TEX * TEX)
    pack, out = Packer(), []
    order = sorted((c for p in parts for c in p["cubes"]), key=lambda c: -(c["size"][1] + c["size"][2]))
    for c in order:
        w, h, d = c["size"]
        c["uv"] = pack.place(2 * (w + d), h + d)
    for p in parts:
        for c in p["cubes"]:
            (w, h, d), (u, v) = c["size"], c["uv"]
            rects = {"top": (u + d, v, w, d, 1.18), "bottom": (u + d + w, v, w, d, .6),
                     "right": (u, v + d, d, h, .84), "front": (u + d, v + d, w, h, 1.0),
                     "left": (u + d + w, v + d, d, h, .84), "back": (u + 2 * d + w, v + d, w, h, .74)}
            for face, (x0, y0, fw, fh, k) in rects.items():
                art = c["faces"].get(face)
                for y in range(fh):
                    for x in range(fw):
                        col = pal[c["col"]]
                        m = k * rnd.uniform(.95, 1.05)
                        side = face not in ("top", "bottom")
                        if side:
                            m *= 1.1 - .28 * y / max(1, fh - 1)
                        if c["style"] == "metal":
                            m *= 1.22 if (x == 0 or y == 0) else (.72 if (x == fw - 1 or y == fh - 1) else 1)
                        elif c["style"] == "crystal":
                            m *= 1.35 if (x + y) % 5 == 0 else (1.12 if x < fw / 2 else .82)
                        elif c["style"] == "cloth":
                            m *= .8 if x % 3 == 2 else 1
                        px, is_glow = shade(col, m), c["glow"]
                        if c["style"] == "ragged" and side and y >= fh - 1 - (x * 7 + fw) % 3 and fh > 3:
                            px = (0, 0, 0, 0)
                        if art and y < len(art) and x < len(art[y]) and art[y][x] != ".":
                            ch = art[y][x]
                            px = (0, 0, 0, 0) if ch == "_" else shade(pal[ch], rnd.uniform(.97, 1.03))
                            is_glow = ch in pal.get("glow", "")
                        i = (y0 + y) * TEX + x0 + x
                        base[i] = px
                        if is_glow and px[3]:
                            glow[i] = px
    png(os.path.join(ASSETS, "textures", "entity", name + ".png"), TEX, TEX, base)
    png(os.path.join(ASSETS, "textures", "entity", name + "_glow.png"), TEX, TEX, glow)
    return [dict(name=p["name"], parent=p["parent"], pivot=p["pivot"], rot=p["rot"],
                 cubes=[{"from": c["frm"], "size": c["size"], "uv": c["uv"], "inflate": c["inflate"]}
                        for c in p["cubes"]]) for p in parts]


def write_geo(name, parts):
    path = os.path.join(ASSETS, "geo", name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"texture_size": TEX, "parts": parts}, f, indent=1)
        f.write("\n")


# ---------------------------------------------------------------- Givrelin / Scoriélin
# Petite bête trapue, dos hérissé de cristaux, cachée derrière un masque de théâtre trop grand.
MASK = ["....mmmmmm..", ".mmmmmmmmmm.", ".mmmmmmmmmm.", "mmddmmmmddmm", "mdeedmmdeedm",
        "mdeedmmdeedm", "mmddmmmmddmm", "mmmmmmtmmmmm", ".mmdmmtmdmm.", ".mmmddddmmm.", "...mmmmmm..."]
MASK = [r.replace(".", "_") for r in MASK]


def rimeling():
    c = lambda f, s: cube(f, s, "c", style="crystal")
    return [
        part("body", (0, 17, 0), [
            cube((-6, -6, -4), (12, 10, 9), "b"), cube((-5, -7, -3), (10, 1, 7), "s"),
            cube((-4, 0, -5), (8, 4, 1), "s")]),
        part("crest", (0, -5, 3), [
            c((-1, -9, -1), (3, 10, 3)), c((-5, -6, 0), (3, 7, 3)), c((3, -5, 0), (2, 6, 2)),
            c((-2, -3, 3), (4, 4, 3))], rot=(-.55, 0, 0), parent="body"),
        part("head", (0, 11, -4), [
            cube((-4, -5, -3), (8, 8, 5), "s"),
            cube((-6, -7, -5), (12, 11, 1), "m", {"front": MASK, "back": ["_" * 12] * 11,
                 "left": ["_"] * 11, "right": ["_"] * 11, "top": ["_" * 12], "bottom": ["_" * 12]})]),
        part("horn_r", (-4, -5, 0), [c((-2, -6, -1), (2, 7, 2)), c((-4, -4, -1), (2, 4, 2))],
             rot=(0, 0, -.45), parent="head"),
        part("horn_l", (4, -5, 0), [c((0, -4, -1), (2, 5, 2)), c((2, -7, -1), (2, 6, 2))],
             rot=(0, 0, .45), parent="head"),
        part("arm_r", (-6, 13, 0), [cube((-3, -1, -2), (3, 6, 4), "b"), cube((-4, 5, -3), (5, 3, 5), "s"),
                                     c((-4, 8, -3), (1, 3, 1)), c((-2, 8, -3), (1, 4, 1)), c((0, 8, -3), (1, 3, 1))]),
        part("arm_l", (6, 13, 0), [cube((0, -1, -2), (3, 6, 4), "b"), cube((-1, 5, -3), (5, 3, 5), "s"),
                                    c((-1, 8, -3), (1, 3, 1)), c((1, 8, -3), (1, 4, 1)), c((3, 8, -3), (1, 3, 1))]),
        part("leg_r", (-3, 20, 0), [cube((-2, 0, -2), (4, 4, 5), "s"), cube((-2, 3, -4), (4, 1, 2), "b")]),
        part("leg_l", (3, 20, 0), [cube((-2, 0, -2), (4, 4, 5), "s"), cube((-2, 3, -4), (4, 1, 2), "b")]),
    ]


RIME = dict(b=rgb("3f6f8f"), s=rgb("284a66"), c=rgb("a9ecf5"), m=rgb("f2eadb"), d=rgb("1d2338"),
            e=rgb("6ff3ff"), t=rgb("4fc4dd"), glow="e")
SLAG = dict(b=rgb("3a3039"), s=rgb("241d27"), c=rgb("ff8b3d"), m=rgb("d8c7a8"), d=rgb("2a1012"),
            e=rgb("ffd24a"), t=rgb("c8402c"), glow="e")

# ---------------------------------------------------------------- Brasero
# Cloche de fonte flottante : braises visibles par les ouïes, masque suspendu, bras de chaînes.
BMASK = ["__mmmmmm__", "_mmmmmmmm_", "mmddmmddmm", "mddedmdedd", "mmddmmddmm", "mmmmttmmmm",
         "_mmmddmmm_", "_mmddddmm_", "__mmmmmm__"]


def cinderbell():
    hide = lambda w, h: {"back": ["_" * w] * h, "left": ["_"] * h, "right": ["_"] * h, "top": ["_" * w],
                         "bottom": ["_" * w]}
    slit = ["............", "............", "............", "..ff.ff.ff..", "..ff.ff.ff..", "..fF.Ff.Ff..",
            "..FF.FF.FF.."]
    link = lambda y: cube((-1, y, -1), (2, 3, 2), "k", style="metal")
    return [
        part("body", (0, 8, 0), [
            cube((-4, -6, -4), (8, 3, 8), "i", style="metal"),
            cube((-6, -3, -6), (12, 9, 12), "i", {f: slit for f in ("left", "right", "back")}, style="metal"),
            cube((-7, 6, -7), (14, 3, 14), "g", style="metal")]),
        part("crest", (0, -6, 0), [cube((-1, -3, -1), (2, 3, 2), "g", style="metal"),
                                    cube((-3, -5, -1), (6, 2, 2), "g", style="metal")], parent="body"),
        part("core", (0, 9, 0), [cube((-4, 0, -4), (8, 4, 8), "f", glow=True), cube((-2, 4, -2), (4, 4, 4), "F", glow=True),
                                  cube((-1, 8, -1), (2, 3, 2), "f", glow=True)], parent="body"),
        part("head", (0, 1, -7), [cube((-5, -5, -1), (10, 9, 1), "m", dict(front=BMASK, **hide(10, 9)))], parent="body"),
        part("arm_r", (-7, 8, 0), [link(0), link(3), link(6), cube((-2, 9, -2), (4, 2, 4), "g", style="metal"),
                                    cube((-3, 11, -3), (6, 4, 6), "i", style="metal"),
                                    cube((-2, 10, -2), (4, 1, 4), "f", glow=True)], rot=(0, 0, .25)),
        part("arm_l", (7, 8, 0), [link(0), link(3), link(6), cube((-1, 9, -3), (2, 2, 5), "g", style="metal"),
                                   cube((-1, 11, -4), (2, 3, 2), "g", style="metal")], rot=(0, 0, -.25)),
    ]


BELL = dict(i=rgb("4a4550"), g=rgb("b9853c"), k=rgb("77717c"), f=rgb("ff8a2a"), F=rgb("ffd966"), m=rgb("efe3cd"),
            d=rgb("2b1a20"), e=rgb("ffb52e"), t=rgb("b5452f"), glow="efF")

# ---------------------------------------------------------------- Vesper
# Chef d'orchestre spectral : longue redingote prune, éventail de laiton au col, cadran-halo, baguette.
VMASK = ["kkkkkkkk", "mmmmmmkk", "mddmmddk", "meemmeed", "mmmmmmkk", "mmtmmkkk", "mmmmkkkk", "kmmkkkkk"]


def vesper():
    b = lambda f, s, **k: cube(f, s, "g", style="metal", **k)
    ray = lambda i, x, y, r, h: part(f"ray_{i}", (x, y, 0), [b((-1, -h, 0), (2, h, 1))], rot=(0, 0, r), parent="halo")
    import math
    rays = []
    for i in range(12):
        a = math.tau * i / 12
        rays.append(ray(i, round(9 * math.sin(a), 2), round(-9 * math.cos(a), 2), round(a, 3), 5 if i % 3 == 0 else 3))
    ring = []
    for i in range(12):
        a = math.tau * (i + .5) / 12
        ring.append(part(f"ring_{i}", (round(8.4 * math.sin(a), 2), round(-8.4 * math.cos(a), 2), 0),
                         [b((-3, -1, 0), (5, 1, 1))], rot=(0, 0, round(a, 3)), parent="halo"))
    lapel = ["pvvwwwvvp", "pvvwwwvvp", "ppvvwvvpp", "ppvvgvvpp", "pppvvvppp", "pppvgvppp", "ppppvpppp", "ppppgpppp",
             "ppppppppp", "ggggggggg"]
    return [
        part("body", (0, -2, 0), [cube((-4, 0, -2), (9, 12, 5), "p", {"front": [r for r in lapel]}),
                                   b((-6, -1, -3), (4, 2, 7)), b((3, -1, -3), (4, 2, 7))]),
        part("head", (0, -3, 0), [cube((-3, -8, -4), (8, 8, 7), "k", {"front": VMASK}),
                                   cube((-4, -9, -3), (10, 3, 7), "h"), cube((3, -11, -2), (4, 3, 5), "h")]),
        part("fan_c", (0, 0, 3), [b((-3, -7, 0), (6, 8, 1))], rot=(.35, 0, 0), parent="body"),
        part("fan_r", (-3, 0, 3), [b((-3, -6, 0), (5, 7, 1))], rot=(.35, 0, -.6), parent="body"),
        part("fan_l", (4, 0, 3), [b((-2, -6, 0), (5, 7, 1))], rot=(.35, 0, .6), parent="body"),
        part("halo", (0, -6, 9), []), *rays, *ring,
        part("arm_r", (-5, 0, 0), [cube((-3, -1, -2), (3, 8, 4), "p"), cube((-3, 7, -2), (3, 6, 3), "v"),
                                    b((-4, 7, -3), (5, 1, 5)), cube((-3, 13, -2), (3, 3, 3), "w")]),
        part("baton", (-1, 15, -2), [cube((-1, -1, -13), (1, 1, 14), "w"), b((-1, -1, -1), (1, 1, 4), inflate=.4),
                                      cube((-1, -1, -14), (1, 1, 1), "e", glow=True, inflate=.3)], parent="arm_r"),
        part("arm_l", (6, 0, 0), [cube((0, -1, -2), (3, 8, 4), "p"), cube((0, 7, -2), (3, 6, 3), "v"),
                                   b((-1, 7, -3), (5, 1, 5)), cube((0, 13, -2), (3, 3, 3), "w")]),
        part("tail", (0, 10, 1), [cube((-5, 0, -2), (4, 13, 5), "p", style="ragged"),
                                   cube((2, 0, -2), (4, 13, 5), "p", style="ragged"),
                                   cube((-1, 0, 1), (3, 10, 2), "v", style="ragged")]),
        part("leg_r", (-2, 10, 0), [cube((-1, 0, -1), (3, 9, 3), "k"), cube((-2, 9, -2), (4, 5, 5), "h"),
                                     b((-2, 9, -2), (4, 1, 5), inflate=.3)]),
        part("leg_l", (3, 10, 0), [cube((-2, 0, -1), (3, 9, 3), "k"), cube((-2, 9, -2), (4, 5, 5), "h"),
                                    b((-2, 9, -2), (4, 1, 5), inflate=.3)]),
    ]


VESP = dict(p=rgb("4a2c5e"), v=rgb("2f8f88"), k=rgb("201a2e"), h=rgb("2c2340"), g=rgb("d9a548"), w=rgb("f2eadb"),
            m=rgb("f6eedf"), d=rgb("2b2140"), e=rgb("66f0d8"), t=rgb("2f8f88"), glow="e")

# ---------------------------------------------------------------- Icônes 16x16
ICONS = {
    "blank_mask": (dict(o="3a3146", m="f2eadb", s="cbbfae", d="2b2140"), """
................
................
..oooooooooooo..
.ommmmmmmmmmmmo.
.ommmmmmmmmmmso.
.omddmmmmmmddso.
.omdddmmmmdddso.
.ommddmmmmddmso.
.ommmmmmmmmmmso.
..ommmmmmmmmso..
..ommmmmmmmmso..
...ommmmmmmso...
....ommmmsso....
.....osssso.....
......oooo......
................"""),
    "mask_vesper": (dict(o="201a2e", m="f6eedf", s="c9b99a", e="66f0d8", g="d9a548", k="4a2c5e"), """
..g....gg....g..
..gg..gggg..gg..
...gggggggggg...
..oooooooooooo..
.ommmmmmmmkkkko.
.ommmmmmmmkkkko.
.omoommmmooookk.
.omeeommoeeokko.
.ommoommmookkko.
.ommmmmmmmkkkko.
..ommmmmmkkkko..
..ommsmmmkkkko..
...ommmmkkkko...
....ommkkkko....
.....oookoo.....
................"""),
    "mask_rimeling": (dict(o="1d2338", m="f2eadb", s="c8d4d8", e="6ff3ff", c="a9ecf5", t="4fc4dd"), """
.c...........c..
.cc...c.c...cc..
..cc.cc.cc.cc...
..ccoooooooocc..
..oommmmmmmmoo..
.ommmmmmmmmmmso.
.omooommmooomso.
.omoeommmoeomso.
.omooommmooomso.
.ommmmmmmmmtmso.
.ommmmmmmmmtmso.
..ommoooooommo..
..ommmmmmmmso...
...ommmmmsso....
....oooooo......
................"""),
    "mask_cinderbell": (dict(o="2b1a20", m="efe3cd", s="cdb78f", e="ffb52e", g="b9853c", r="b5452f"), """
.......gg.......
.....gggggg.....
......gggg......
...oooooooooo...
..ommmmmmmmmmo..
..ommmmmmmmmso..
.omooommmooomso.
.omoeeommeeomso.
.omooommmooomso.
.ommmmrrmmmmmso.
..ommmrrmmmmso..
..ommoooooomso..
...omoeeeeoso...
....omoooomo....
.....oooooo.....
................"""),
    "mask_slagling": (dict(o="2a1012", m="d8c7a8", s="a88f72", e="ffd24a", c="ff8b3d", t="c8402c"), """
.c...........c..
.cc...c.c...cc..
..cc.cc.cc.cc...
..ccoooooooocc..
..oommmmmmmmoo..
.ommmmtmmmmmmso.
.omooommtooomso.
.omoeommmoeomso.
.omooommmooomso.
.ommmmmmtmmmmso.
.ommooooooommso.
..omoeoeoeommo..
..ommoooooomo...
...ommmmmsso....
....oooooo......
................"""),
    "focus_drop": (dict(o="17404a", a="2f8f88", b="66f0d8", w="e9fffa", g="d9a548"), """
......gggg......
......gooo......
.......oo.......
......oooo......
.....oabbao.....
....oabbbbao....
...oabwbbbbao...
..oabwwbbbbbao..
..oabwbbbbbbao..
..oabbbbbbbbao..
..oaabbbbbbaao..
..oaaabbbbaaao..
...oaaaaaaaao...
....ooaaaaoo....
......oooo......
................"""),
    "loge_key": (dict(o="3b2410", g="d9a548", l="f7d98b", p="4a2c5e", e="66f0d8"), """
................
...oooo.........
..ogllgo........
.oglooogo.......
.olopeogo.......
.ogoeeogo.......
.oggoooggo......
..ogggggggo.....
...oooogggo.....
......oogggo....
........oggo....
.........oggo.o.
..........oggogo
.........ogogggo
..........o.oggo
.............oo."""),
    "invitation": (dict(o="3a3146", w="f2eadb", s="d4c6ad", g="d9a548", p="4a2c5e", t="2f8f88"), """
................
................
.oooooooooooooo.
.owwwwwwwwwwwwo.
.oswwwwwwwwwwso.
.owswwwwwwwwswo.
.owwswwwwwwswwo.
.owwwsgppgswwwo.
.owwwgpttpgwwwo.
.owwswgppgwswwo.
.owswwwggwwwswo.
.oswwwwwwwwwwso.
.owwwwwwwwwwwwo.
.oooooooooooooo.
................
................"""),
}


def icons():
    for name, (pal, art) in ICONS.items():
        rows = art.strip("\n").split("\n")
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), (name, [len(r) for r in rows])
        px = [(0, 0, 0, 0) if ch == "." else rgb(pal[ch]) for r in rows for ch in r]
        png(os.path.join(ASSETS, "textures", "item", name + ".png"), 16, 16, px)
        model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"personacraft:item/{name}"}}
        path = os.path.join(ASSETS, "models", "item", name + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        json.dump(model, open(path, "w"), indent=2)
    for egg in ("rimeling", "cinderbell", "slagling"):
        json.dump({"parent": "minecraft:item/template_spawn_egg"},
                  open(os.path.join(ASSETS, "models", "item", egg + "_spawn_egg.json"), "w"), indent=2)
    # icône du mod : masque de Vesper agrandi x8
    pal, art = ICONS["mask_vesper"]
    rows = art.strip("\n").split("\n")
    px = [rgb("1b1430") if rows[y // 8][x // 8] == "." else rgb(pal[rows[y // 8][x // 8]])
          for y in range(128) for x in range(128)]
    png(os.path.join(ASSETS, "icon.png"), 128, 128, px)


if __name__ == "__main__":
    write_geo("rimeling", build("rimeling", RIME, rimeling()))
    write_geo("slagling", build("slagling", SLAG, rimeling()))
    write_geo("cinderbell", build("cinderbell", BELL, cinderbell()))
    write_geo("vesper", build("vesper", VESP, vesper()))
    icons()
    print("OK : 4 designs 3D et", len(ICONS), "icônes générés")
