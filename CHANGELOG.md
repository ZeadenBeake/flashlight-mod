# Changelog

## 1.1.0

### Added
- **Flares**: cheap, disposable, throwable lights. They bounce and fall rather than sticking, deal 1 damage on a direct
  hit, and can't be picked up. Each one burns for exactly one minute: full brightness for 45 s, dimming to half over
  the next 12 s, then sputtering out over the last 3 s. A client config option (`sputter`) replaces the sputter with a
  smooth fade for anyone sensitive to flicker.
  - Craft 8 at a time: gunpowder + paper + stick. Add a dye for a dyed flare (undyed is warm white).
  - Recolor: 8 flares of any colors + 1 dye = 8 flares in that color.
  - Dispensers can throw them.
- **Flarrows**: a flare on an arrow, fired from any bow or crossbow (including modded ones, via the
  `minecraft:arrows` tag, and from dispensers).
  - They stick to blocks and to the entities they hit, and ride along with them.
  - Fixed 1 point of damage, regardless of draw strength or enchantments. Can't be picked up.
  - Same one-minute burn, light and colors as flares.
  - Craft 8 at a time: gunpowder + paper + arrow (+ a dye), or 1 arrow + 8 flares. If those flares are all one color
    the flarrows keep it, otherwise they come out undyed. Recolor: 8 flarrows + 1 dye.
  - The light is pushed out of the block a flarrow is stuck in, at any angle.
- Client config for flare light: `radius`, `brightness`, `sputter`, `maxLights` (only the nearest N flares get a light).
- Creative tab entries for flares and flarrows in all 16 dye colors.
- This changelog, and a rolling "Latest build" pre-release from every push to `main`.

### Changed
- Releases pushed with a `v*` tag now use the matching section of this file as their notes.

## 1.0.0

- Initial release: a flashlight with a Veil spot-light beam, powered by FE from an internal buffer or any installed
  FE-storing item (Mekanism and other tech-mod batteries work), plus a craftable disposable battery.
