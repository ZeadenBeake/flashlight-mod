#!/usr/bin/env python3
"""
Generates the flare crafting recipes:

  * gunpowder + paper + stick          -> 8 undyed (warm white) flares
  * gunpowder + paper + stick + <dye> -> 8 flares of that colour
  * 8 flares (any colours) + <dye>     -> 8 flares of that colour (recolouring)

and the same for flarrows with an arrow in place of the stick (arrow + 8 flares -> 8 flarrows is a custom recipe in Java).

The stick is what keeps the undyed recipe from also matching vanilla's firework rocket recipes (gunpowder + paper);
the dyed recipes use it too, for consistency.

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


def write(name, ingredients, components=None, group="flashlight:flare"):
    result = {"id": "flashlight:flare", "count": 8}
    if components:
        result["components"] = components
    with open(os.path.join(OUT, name + ".json"), "w") as fh:
        json.dump({"type": "minecraft:crafting_shapeless", "category": "equipment", "group": group,
                   "ingredients": ingredients, "result": result}, fh, indent=2)
        fh.write("\n")


base = [{"item": "minecraft:gunpowder"}, {"item": "minecraft:paper"}, {"item": "minecraft:stick"}]
write("flare", base)
for name, rgb in colors:
    dye = name.lower()
    dyed = {"minecraft:dyed_color": {"rgb": int(rgb, 16), "show_in_tooltip": False}}
    write(f"flare_{dye}", base + [{"tag": f"c:dyes/{dye}"}], dyed)
    # An item ingredient matches a flare of any colour (components are ignored).
    write(f"flare_recolor_{dye}", [{"item": "flashlight:flare"}] * 8 + [{"tag": f"c:dyes/{dye}"}], dyed,
          group="flashlight:flare_recolor")

# ---- flarrows: the same, with an arrow in place of the stick; plus recolouring ----
def write_arrow(name, ingredients, components=None, group="flashlight:flarrow"):
    result = {"id": "flashlight:flarrow", "count": 8}
    if components:
        result["components"] = components
    with open(os.path.join(OUT, name + ".json"), "w") as fh:
        json.dump({"type": "minecraft:crafting_shapeless", "category": "equipment", "group": group,
                   "ingredients": ingredients, "result": result}, fh, indent=2)
        fh.write("\n")


arrow_base = [{"item": "minecraft:gunpowder"}, {"item": "minecraft:paper"}, {"item": "minecraft:arrow"}]
write_arrow("flarrow", arrow_base)
for name, rgb in colors:
    dye = name.lower()
    dyed = {"minecraft:dyed_color": {"rgb": int(rgb, 16), "show_in_tooltip": False}}
    write_arrow(f"flarrow_{dye}", arrow_base + [{"tag": f"c:dyes/{dye}"}], dyed)
    write_arrow(f"flarrow_recolor_{dye}", [{"item": "flashlight:flarrow"}] * 8 + [{"tag": f"c:dyes/{dye}"}], dyed,
                group="flashlight:flarrow_recolor")
print(f"wrote {2 * (1 + 2 * len(colors))} recipes")
