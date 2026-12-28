# Radial Menu

[![CurseForge downloads](https://cf.way2muchnoise.eu/1899635.svg)](https://www.curseforge.com/minecraft/mc-mods/radial-menu-modern)

Hold a key, point at an entry, let go. A wheel of keybindings, chat commands, submenus and Lua scripts for Minecraft
1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2, 26.2, 26.3 and 26.4 (NeoForge, Fabric). It is client-side only, so it works
on any server. Fabric needs Fabric API.

This is a port of [GTNH Radial Menu](https://github.com/Navatusein/GTNH-Radial-Menu) by Navatusein for Minecraft
1.7.10. Not affiliated with the GTNH team.

## Using it

Hold R to open the wheel and let go over an entry to run it. A keybinding entry presses the binding even when no key is
assigned to it.

| Input | Does |
|---|---|
| R, held | Opens the wheel |
| Right click | One step back |
| Esc | Closes the wheel |
| Shift + click | Edits the entry under the cursor, or the menu's settings in the middle |

Switching profiles and opening the editor have keys of their own in Controls, unbound to start with. `/radialmenu edit`
opens the profile manager and `/radialmenu reload` reads the files again.

Profiles are in `<game folder>/RadialMenu/profiles`, and settings are in `config/RadialMenu/general.cfg` or in the
mod's config screen (on Fabric through Mod Menu). The file formats match 1.7.10, so you can bring your profiles over.
See [the profile format](docs/PROFILE_FORMAT.md) and [scripting](docs/SCRIPTING.md).

## Extra actions

The "Extra" tab in the editor has things the 1.7.10 mod does not do:

- copy a line to the clipboard
- open chat with a line typed for you to finish
- open options, video, sound, control, key bind or statistics screens
- use an item from anywhere in your inventory, then go back to what you were holding (it is a right click, so if the
  item does nothing, what is in your off hand is right-clicked instead; food and drink there are not finished)
- put on a saved set of armour and off-hand item

For sneak, sprint or walk locks, use a keybinding entry in toggle mode.

## Differences from 1.7.10

- `{y}` and the script's `player.y` are the height of your feet. On 1.7.10 they were at eye height.
- `world.lookingAt()` gives today's ids and a `meta` of 0, so old scripts that compare them need changing.
- A few 1.7.10 item names now mean something else (`snow`, `melon`, `nether_brick`, `pumpkin`, `stone_stairs`,
  `grass`). Pick those icons again.
- Player heads saved by 1.7.10 are fetched again the next time you see the player.
- A profile is named after its file, so a copied file is a profile of its own.
- The config screen is a recreation of the Forge 1.7.10 one that the original uses.
- The scroll arrows over the action tabs show `<` and `>` instead of `...`.

## Building

`tools/build.sh all` builds every version into `dist/dev/`. `tools/build.sh 26.2` builds one.

## License

MIT. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
