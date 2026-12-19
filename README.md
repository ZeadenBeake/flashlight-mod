# Flashlight

A Minecraft **1.21.1 / NeoForge** mod that adds a flashlight powered by Forge Energy (FE).
The beam is a [Veil](https://github.com/FoundryMC/Veil) deferred **spot light**. No light-level tricks or invisible
light blocks are involved, so it's a real directional cone that follows your hand, and other players see it too.

## Features

- **Flashlight**: right-click to toggle. Drains FE while lit (default 2 FE/tick) and clicks off when it runs dry.
- **Two power sources**, used internal-buffer-first:
  - an **internal buffer** (default 10,000 FE), and
  - an optional **battery slot** that accepts **any item exposing the standard NeoForge FE item capability**
    (`Capabilities.EnergyStorage.ITEM`). That's the common interface tech mods use, so Mekanism energy tablets and
    other mods' rechargeable batteries just work (tested against Mekanism 10.7.19) and stay installed as they drain.
- **Disposable Flashlight Battery**: a craftable, pre-charged (default 50,000 FE) battery so the mod works on its own.
  It is not rechargeable and is used up when empty.
- **Charge it with anything that speaks FE.** The flashlight exposes an FE item capability that fills the internal
  buffer first and then an installed rechargeable battery. It can't be drained from the outside.
- **Bundle-style battery slot** (no GUI): in any inventory screen, right-click a battery onto the flashlight (or the
  flashlight onto a battery) to install it. Right-click the flashlight with an empty cursor to take the battery out.
- Energy bar on the item, tooltip with charge and battery info.
- Creative players don't consume power.

### Flarrows

A flare on an arrow. Fire it from **any bow or crossbow** (it's in the `minecraft:arrows` tag, so modded bows work
too, and dispensers can shoot it). Unlike thrown flares it **sticks**: in blocks, and in the entities it hits, riding
along with them. It deals a fixed 1 point of damage (draw strength, Power and the like don't matter), burns on the same
one-minute timeline with the same light, colors and sputter as a flare, and can't be picked up.

- **Craft** 8 at a time like flares, with an arrow in place of the stick: gunpowder + paper + arrow (+ a dye).
- **Or** put 1 arrow and 8 flares in the grid for 8 flarrows. If the 8 flares are all one color the flarrows keep it;
  mixed colors give undyed flarrows. (This recipe is code-defined, so recipe viewers like JEI may not list it.)
- **Recolor** like flares: 8 flarrows + one dye = 8 flarrows in that color.

### Flares

Disposable throwable lights, and a Veil point light that follows each one.

- **Throw** with right-click (dispensers can fire them too). They bounce, roll and fall off edges rather than sticking,
  can't be picked back up, and deal **1 point of damage** to the first entity they hit.
- **Craft** 8 at a time: gunpowder + paper + a stick for undyed (warm white) flares, adding **a dye** for dyed ones. Any vanilla dye tints both the item and the light (black gives a blacklight violet). To **recolor**,
  put 8 flares of any colors plus one dye in the grid to get 8 flares in that dye's color. (The stick keeps the undyed
  recipe from clashing with vanilla's firework rocket recipes, which also use gunpowder + paper.)
- **Lifetime: exactly one minute.** Full brightness for 45 s, dimming to half over the next 12 s, then a 3 s sputter
  as it dies. If flashing lights bother you, set `sputter = false` in the client config for a smooth, flicker-free fade
  (half brightness, then a one second fade to nothing) instead.
- Like the flashlight beam, flare light is visual only: it doesn't change the block light level or mob spawning.

### Recipes

| Item | Pattern |
|------|---------|
| Flashlight | glass pane / iron, redstone, iron / iron (`" G "`, `"IRI"`, `" I "`) |
| Flarrows | gunpowder + paper + arrow: 8 (+ dye for dyed); 1 arrow + 8 flares: 8; 8 flarrows + dye: recolor |
| Flares | gunpowder + paper + stick: 8 flares; add a dye for 8 dyed flares; 8 flares + dye: recolor |
| Disposable Flashlight Battery | copper ingot on top, then two rows of iron, redstone, iron (crafted fully charged) |

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.x
- [Veil](https://modrinth.com/mod/veil) 4.6.0+ (**client only**; dedicated servers don't need it)

Veil's deferred lighting is also what other Veil lights use, so shader packs follow Veil's own compatibility rules.
If you use Iris, see Veil's notes on its light compat.

## Configuration

- `flashlight-server.toml` (synced to clients): `flashlightCapacity`, `batteryCapacity`, `transferRate`,
  `energyPerTick`.
- `flashlight-client.toml`: beam `range`, `coneAngle`, `edgeSoftness`, `brightness`, `blockShadows` (Veil's cheap
  block-based occlusion), `beamVisibility` (in-air volumetric haze; 0 = off); flare `radius`, `brightness`, `sputter` and `maxLights`.

## Building

```bash
./gradlew build        # jar in build/libs
./gradlew runClient    # dev client with Veil on the classpath
```

Java 21 is required. CI (`.github/workflows/build.yml`) builds every push and pull request and uploads the jar as a
workflow artifact. Every push to `main` (or the "Run workflow" button on `main`) also refreshes a rolling **Latest
build** pre-release with the jar attached. Pushing a tag such as `v1.0.0` publishes a permanent versioned release;
bump `mod_version` in `gradle.properties` to match first, since it names the jar.

## Design notes

- Power drain is billed server-side in 10-tick chunks. Every change to a stack's components is synced to the owner
  and all nearby players, so draining every tick would resend the stack 20 times a second.
- State lives in data components: `flashlight:energy`, `flashlight:active`, `flashlight:battery` (a one-slot
  `ItemContainerContents`, chosen because it has proper `equals`; a raw `ItemStack` component would not).
- Everything Veil-specific is in `dev.flashlight.client.BeamManager`, which is only ever loaded on the client.

## Assets & licensing

- Code: [MIT](LICENSE).
- Models and textures are **original work** made for this project, released under the same MIT license
  (CC0-equivalent for practical purposes). They are plain vanilla JSON cuboid models plus 16x16 palette textures,
  regenerated by `tools/gen_assets.py`; no third-party artwork is included, so there is nothing to attribute.
- Veil is LGPL-3.0 and is used as an unmodified runtime dependency (not bundled in this repository or jar).
