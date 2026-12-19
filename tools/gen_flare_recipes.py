#!/usr/bin/env python3
"""
Generates the flare crafting recipes: gunpowder + paper (+ optional dye) -> 8 flares.

    python3 tools/gen_flare_recipes.py

Dye colours are read from FlareColors.java so there is a single source of truth. Any dye in the matching
`c:dyes/<colour>` item tag works, so other mods' dyes count too.
"""
import json
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))
JAVA = os.path.join(HERE, "..", "src", "main", "java", "dev", "flashlight", "FlareColors.java")
OUT = os.path.join(HERE, "..", "src", "main", "resources", "data", "flashlight", "recipe")

colors = re.findall(r"DyeColor\.([A-Z_]+),\s*0x([0-9A-Fa-f]{6})", open(JAVA).read())
assert len(colors) == 16, f"expected 16 dye colours, found {len(colors)}"
os.makedirs(OUT, exist_ok=True)


def write(name, ingredients, components=None):
    result = {"id": "flashlight:flare", "count": 8}
    if components:
        result["components"] = components
    with open(os.path.join(OUT, name + ".json"), "w") as fh:
        json.dump({"type": "minecraft:crafting_shapeless", "category": "equipment", "group": "flashlight:flare",
                   "ingredients": ingredients, "result": result}, fh, indent=2)
        fh.write("\n")


base = [{"item": "minecraft:gunpowder"}, {"item": "minecraft:paper"}]
write("flare", base)
for name, rgb in colors:
    dye = name.lower()
    write(f"flare_{dye}", base + [{"tag": f"c:dyes/{dye}"}],
          {"minecraft:dyed_color": {"rgb": int(rgb, 16), "show_in_tooltip": False}})
print(f"wrote {len(colors) + 1} recipes")
