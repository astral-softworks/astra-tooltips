# Astra Tooltips

Animated item tooltips for Minecraft 26.1.2, on Fabric and NeoForge.

- Themes: Astra (default), Dungeons, Bedrock, Jade, Enhanced Vanilla (rarity banner with the item or 3D model on top, coloured enchantment levels, rarity and type tags; hold Shift for stats)
- The Cozy theme is a warm pixel card with a little cat, bunny, capybara, axolotl, bear or frog on top, and optional effects: stitches, floating hearts, stars or leaves, a shine sweep, a rarity ring, a shadow and a corner heart. Pick a palette or change every color of the card in the settings (F8, then Customize cozy) or under `cozyColors` in the config file
- The Astra theme is a calm dark panel with a slow color glow, a wavy (or straight) line that shows the durability, and a soft ripple when you hover a new item
- Effects by rarity, each switchable in every theme: glow, sparkles, light rays, shimmer on enchanted items, drips on cursed items
- Enchantment names act out what they do, letter by letter in real pixels: Fire Aspect burns, Sharpness gets sliced, Protection shrugs off a hit. All 43 vanilla enchantments have their own animation, and enchantments from other mods get a color of their own
- Item icon, rarity line and a 3D preview for armor, elytra and animal gear
- Tooltips glide and resize between items and fade out when you stop hovering
- Long tooltips scroll with the mouse wheel
- Press F8 in any inventory to open the settings, or edit `config/astra_tooltips.json`

Fabric needs [Fabric API](https://modrinth.com/mod/fabric-api). NeoForge needs nothing else.

Build with `./gradlew build` inside `fabric/` or `neoforge/` (Java 25). Shared code is in `common/`.

## License

[PolyForm Noncommercial 1.0.0](LICENSE.md). You can fork, change and share it for free, but you can't make money from it. Modpacks can include the official files, even if the pack earns rewards. Keep the copyright notice when you share it.
