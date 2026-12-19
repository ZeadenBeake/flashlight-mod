#!/usr/bin/env python3
"""
Generates the flashlight/battery item models and textures. Original work, released under the project's MIT license.

    python3 tools/gen_assets.py

Models are plain vanilla JSON cuboid models (open them in Blockbench to tweak); textures are 16x16 palette swatches.
Each material is a 4x4 swatch, and every face maps onto one swatch.
"""
import json
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "flashlight")
MODID = "flashlight"

# swatch name -> (column, row) in the 4x4 grid of 4x4px swatches
SWATCHES = {"casing": (0, 0), "metal": (1, 0), "rubber": (2, 0), "accent": (3, 0),
            "lens": (0, 1), "button": (1, 1), "band": (2, 1), "terminal": (3, 1)}


def shade(base, rng, spread=7):
    n = rng.randint(-spread, spread)
    return tuple(max(0, min(255, c + n)) for c in base) + (255,)


def make_texture(path, colors, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for name, (cx, cy) in SWATCHES.items():
        base = colors[name]
        for y in range(4):
            for x in range(4):
                # light from the top-left: a simple 2-tone bevel so faces don't look flat
                bevel = 10 if (x == 0 or y == 0) else (-12 if (x == 3 or y == 3) else 0)
                r, g, b, a = shade(base, rng, 4)
                img.putpixel((cx * 4 + x, cy * 4 + y),
                             (max(0, min(255, r + bevel)), max(0, min(255, g + bevel)), max(0, min(255, b + bevel)), a))
    img.save(path)


def uv_of(name):
    cx, cy = SWATCHES[name]
    return [cx * 4, cy * 4, cx * 4 + 4, cy * 4 + 4]


def cube(frm, to, swatch):
    uv = uv_of(swatch)
    return {"from": frm, "to": to,
            "faces": {f: {"uv": uv, "texture": "#0"} for f in ("north", "east", "south", "west", "up", "down")}}


def write(path, data):
    with open(path, "w") as fh:
        json.dump(data, fh, indent=2)
        fh.write("\n")


DISPLAY = {
    # Tilted forward in the hand like a tool. The "tip" (lens / terminal) is +Y in the model.
    # Vanilla's "handheld" transforms assume a flat sprite whose tip sits on the 45-degree diagonal; our model's tip
    # is straight up the Y axis, so the Z rotations below are vanilla's minus 45 degrees.
    "thirdperson_righthand": {"rotation": [0, -90, 10], "translation": [0, 3, 1], "scale": [0.75, 0.75, 0.75]},
    "thirdperson_lefthand": {"rotation": [0, 90, -10], "translation": [0, 3, 1], "scale": [0.75, 0.75, 0.75]},
    "firstperson_righthand": {"rotation": [0, -90, -20], "translation": [1.13, 3.2, 1.13], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 90, 20], "translation": [1.13, 3.2, 1.13], "scale": [0.4, 0.4, 0.4]},
    "gui": {"rotation": [30, 225, 0], "translation": [0, -0.5, 0], "scale": [0.95, 0.95, 0.95]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -1, 0], "scale": [0.9, 0.9, 0.9]},
}

# ---- flashlight ----------------------------------------------------------------------------------------------------
FLASHLIGHT_ELEMENTS = [
    cube([6.5, 0, 6.5], [9.5, 1, 9.5], "rubber"),            # tail cap
    cube([6, 1, 6], [10, 9, 10], "casing"),                   # body
    cube([5.75, 2, 5.75], [10.25, 2.75, 10.25], "rubber"),    # grip rings
    cube([5.75, 4, 5.75], [10.25, 4.75, 10.25], "rubber"),
    cube([5.75, 6, 5.75], [10.25, 6.75, 10.25], "rubber"),
    cube([7.25, 7.2, 5.4], [8.75, 8.6, 6], "button"),         # switch
    cube([5.5, 9, 5.5], [10.5, 10, 10.5], "metal"),           # neck
    cube([5, 10, 5], [11, 13, 11], "metal"),                  # head
    cube([4.75, 13, 4.75], [11.25, 14.25, 5.5], "rubber"),    # bezel (four walls so the lens sits recessed)
    cube([4.75, 13, 10.5], [11.25, 14.25, 11.25], "rubber"),
    cube([4.75, 13, 5.5], [5.5, 14.25, 10.5], "rubber"),
    cube([10.5, 13, 5.5], [11.25, 14.25, 10.5], "rubber"),
    cube([5.5, 13, 5.5], [10.5, 13.6, 10.5], "lens"),         # lens
]

# ---- battery -------------------------------------------------------------------------------------------------------
BATTERY_ELEMENTS = [
    cube([5, 0, 5], [11, 10, 11], "casing"),
    cube([4.75, 1, 4.75], [11.25, 2.5, 11.25], "band"),
    cube([4.75, 7.5, 4.75], [11.25, 9, 11.25], "band"),
    cube([6.5, 10, 6.5], [9.5, 11.5, 9.5], "terminal"),
    cube([7, 11.5, 7], [9, 12, 9], "terminal"),
]


def make_flare_textures(tex_dir):
    """16x16 flare, diagonal. Layer 0 is the untinted paper tube; layer 1 is white and gets tinted by the dye."""
    tube = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    tint = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # tube runs from (3,12) up-right to (10,5); 3px wide diagonal band
    for i in range(0, 8):
        x, y = 3 + i, 12 - i
        for dx, dy, col in ((0, 0, (88, 90, 98)), (1, 0, (66, 68, 76)), (0, 1, (66, 68, 76)), (-1, 0, (112, 114, 122)), (0, -1, (112, 114, 122))):
            tube.putpixel((x + dx, y + dy), col + (255,))
    for (x, y) in ((2, 13), (3, 13), (2, 12), (1, 14), (2, 14), (3, 14), (1, 13)):  # dark end cap + fuse
        tube.putpixel((x, y), (40, 40, 46, 255))
    # tinted band around the middle of the tube and the glowing head at the far end
    for (x, y, v) in ((6, 9, 255), (7, 8, 255), (5, 9, 235), (6, 10, 235), (7, 9, 235), (6, 8, 235)):
        tint.putpixel((x, y), (v, v, v, 255))
    for (x, y, v) in ((10, 5, 255), (11, 4, 255), (11, 5, 255), (10, 4, 240), (12, 3, 255), (11, 3, 235), (12, 4, 235),
                      (9, 5, 235), (10, 6, 235), (12, 2, 200), (13, 2, 170), (13, 3, 200), (12, 1, 150)):
        tint.putpixel((x, y), (v, v, v, 255))
    tube.save(os.path.join(tex_dir, "flare.png"))
    tint.save(os.path.join(tex_dir, "flare_tint.png"))


def dye_colors():
    """(name, rgb) pairs from FlareColors.java, in declaration order."""
    import re
    src = open(os.path.join(ROOT, "..", "..", "..", "java", "dev", "flashlight", "FlareColors.java")).read()
    return [(n.lower(), int(h, 16)) for n, h in re.findall(r"DyeColor\.([A-Z_]+),\s*0x([0-9A-Fa-f]{6})", src)]


def make_flarrow_item_textures(tex_dir):
    """16x16 arrow item: layer 0 is the shaft + fletching, layer 1 (white, tinted) is the flare head at the tip."""
    shaft = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    tint = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(2, 11):
        shaft.putpixel((i, 15 - i), (140, 104, 62, 255))
    for i in range(2, 10):
        shaft.putpixel((i + 1, 15 - i), (104, 76, 44, 255))
    for (x, y) in ((0, 15), (1, 15), (0, 14), (1, 14), (2, 13), (1, 13), (2, 15), (0, 13), (3, 14)):  # fletching
        shaft.putpixel((x, y), (214, 214, 220, 255))
    for (x, y, v) in ((11, 4, 255), (12, 3, 255), (12, 4, 240), (11, 3, 235), (13, 2, 255), (12, 2, 235), (13, 3, 240),
                      (14, 1, 220), (14, 2, 200), (13, 1, 190), (15, 0, 160), (10, 5, 235), (11, 5, 220)):
        tint.putpixel((x, y), (v, v, v, 255))
    shaft.save(os.path.join(tex_dir, "flarrow.png"))
    tint.save(os.path.join(tex_dir, "flarrow_tint.png"))


def make_flarrow_entity_textures(ent_dir):
    """32x32 textures laid out for vanilla's ArrowRenderer: the shaft quads sample u 0-16 / v 0-5, tail plates u 0-5 / v 5-10.
    One texture per dye (plus undyed), because the arrow renderer has no tinting."""
    names = [("undyed", 0xFFD9A8)] + dye_colors()
    os.makedirs(ent_dir, exist_ok=True)
    for name, rgb in names:
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        head = ((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255)
        glow = tuple(min(255, c + 70) for c in head)
        # shaft side: 16x5. fletching on the left (u 0-3), wood in the middle, flare head on the right (u 11-15).
        for u in range(16):
            for v in range(5):
                if u < 4:
                    col = (214, 214, 220) if (u + v) % 2 == 0 else (178, 178, 188)
                elif u < 11:
                    col = (140, 104, 62) if 1 <= v <= 3 else (104, 76, 44)
                else:
                    col = glow if 1 <= v <= 3 else head
                if v in (0, 4) and u >= 4 and u < 11:
                    col = (104, 76, 44)
                img.putpixel((u, v), col + (255,))
        # tail plates: 5x5 at (0,5)
        for u in range(5):
            for v in range(5, 10):
                img.putpixel((u, v), (214, 214, 220, 255) if (u + v) % 2 == 0 else (178, 178, 188, 255))
        img.save(os.path.join(ent_dir, f"flarrow_{name}.png"))


def main():
    tex_dir = os.path.join(ROOT, "textures", "item")
    mdl_dir = os.path.join(ROOT, "models", "item")
    os.makedirs(tex_dir, exist_ok=True)
    os.makedirs(mdl_dir, exist_ok=True)

    base = {"casing": (214, 168, 38), "metal": (150, 156, 166), "rubber": (30, 31, 35), "accent": (200, 160, 40),
            "button": (200, 40, 40), "band": (225, 170, 30), "terminal": (190, 192, 198)}
    make_texture(os.path.join(tex_dir, "flashlight_off.png"), {**base, "lens": (70, 100, 112)}, 1)
    make_texture(os.path.join(tex_dir, "flashlight_on.png"), {**base, "lens": (255, 247, 210), "metal": (172, 178, 186)}, 1)
    make_texture(os.path.join(tex_dir, "battery.png"),
                 {**base, "casing": (38, 120, 70), "lens": (70, 100, 112), "band": (225, 175, 35), "button": (200, 40, 40)}, 2)

    make_flare_textures(tex_dir)
    make_flarrow_item_textures(tex_dir)
    make_flarrow_entity_textures(os.path.join(ROOT, "textures", "entity", "flarrow"))
    write(os.path.join(mdl_dir, "flarrow.json"),
          {"parent": "minecraft:item/generated",
           "textures": {"layer0": f"{MODID}:item/flarrow", "layer1": f"{MODID}:item/flarrow_tint"}})
    write(os.path.join(mdl_dir, "flare.json"),
          {"parent": "minecraft:item/generated",
           "textures": {"layer0": f"{MODID}:item/flare", "layer1": f"{MODID}:item/flare_tint"}})

    write(os.path.join(mdl_dir, "upright_display.json"), {"display": DISPLAY, "gui_light": "side"})
    write(os.path.join(mdl_dir, "flashlight_base.json"),
          {"parent": f"{MODID}:item/upright_display", "elements": FLASHLIGHT_ELEMENTS})
    write(os.path.join(mdl_dir, "flashlight_on.json"),
          {"parent": f"{MODID}:item/flashlight_base",
           "textures": {"0": f"{MODID}:item/flashlight_on", "particle": f"{MODID}:item/flashlight_on"}})
    write(os.path.join(mdl_dir, "flashlight.json"),
          {"parent": f"{MODID}:item/flashlight_base",
           "textures": {"0": f"{MODID}:item/flashlight_off", "particle": f"{MODID}:item/flashlight_off"},
           "overrides": [{"predicate": {f"{MODID}:active": 1}, "model": f"{MODID}:item/flashlight_on"}]})
    write(os.path.join(mdl_dir, "battery.json"),
          {"parent": f"{MODID}:item/upright_display", "elements": BATTERY_ELEMENTS,
           "textures": {"0": f"{MODID}:item/battery", "particle": f"{MODID}:item/battery"}})


if __name__ == "__main__":
    main()
