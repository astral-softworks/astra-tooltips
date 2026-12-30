# Astra Tooltips

Animated item tooltips for Minecraft 26.1.2, on Fabric and NeoForge.

- Themes: Astra (default), Dungeons, Bedrock, Jade, Enhanced Vanilla (rarity banner with the item or 3D model on top, coloured enchantment levels, rarity and type tags; hold Shift for stats)
- The Astra theme is a calm dark panel with a slow color glow, a wavy (or straight) line that shows the durability, and a soft ripple when you hover a new item
- Effects by rarity in the other themes: glow, sparkles, light rays, shimmer on enchanted items, drips on cursed items
- Enchantments flow through the tooltip as strands of light that act out what they do (hits glance off Protection, Breach shatters armor); up to three weave together, brighter at higher levels, and each name is colored like its strand (works with enchantments from other mods too)
- Item icon, rarity line and a 3D preview for armor, elytra and animal gear
- Tooltips glide and resize between items and fade out when you stop hovering
- Long tooltips scroll with the mouse wheel
- Press F8 in any inventory to open the settings, or edit `config/astra_tooltips.json`

Fabric needs [Fabric API](https://modrinth.com/mod/fabric-api). NeoForge needs nothing else.

Build with `./gradlew build` inside `fabric/` or `neoforge/` (Java 25). Shared code is in `common/`.

## License

[PolyForm Noncommercial 1.0.0](LICENSE.md). You can fork, change and share it for free, but you can't make money from it. Modpacks can include the official files, even if the pack earns rewards. Keep the copyright notice when you share it.
