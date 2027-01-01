# Astra Tooltips

Animated item tooltips for Minecraft 26.1.2, on Fabric and NeoForge.

- Themes: Astra (default), Dungeons, Bedrock, Jade, Enhanced Vanilla (rarity banner with the item or 3D model on top, coloured enchantment levels, rarity and type tags)
- A nod to JoJo: hover over a clock and the Cozy buddy stops time in a little black and white bubble, or over a Legendary or Ancient item for menacing letters (turn it off with JoJo references in the settings)
- The Sigil theme is an illuminated card: studs along a two-metal frame, the item in a diamond with something turning round it, and a scene behind the text that follows the item, such as vines, snow, water, embers or constellations
- The Cozy theme is a warm pixel card with a little cat, puppy, cncbunni, capybara, axolotl, bear or frog on top, and optional effects: stitches, floating hearts, stars or leaves, a shine sweep, a rarity ring, a shadow and a corner heart. Pick a palette or change every color of the card in the settings (F8, then Customize Cozy under Look) or under `cozyColors` in the config file
- The Astra theme is a calm dark panel with a slow color glow, a wavy (or straight) line that shows the durability, and a soft ripple when you hover a new item
- Effects by rarity, each switchable in every theme: glow, waves of color, sparkles, light rays, shimmer on enchanted items
- A card above the hotbar when you switch items (hold Shift for more)
- Shulker boxes show what is inside, and food shows hunger and saturation as icons
- Draw your own Cozy buddy, pixel by pixel
- Cozy's buddy reacts to the item: sniffs food, hides from TNT, wears a helmet for armor, cries over a nearly broken tool and dozes off
- A rare item lights up and throws sparks the first time you look at it
- Enchantment names act out what they do, letter by letter in real pixels: Fire Aspect burns, Sharpness gets sliced, Protection shrugs off a hit. All 43 vanilla enchantments have their own animation, and enchantments from other mods get a color of their own
- Item icon, rarity line and a 3D preview for armor, elytra and animal gear
- Tooltips glide and resize between items and fade out when you stop hovering
- Long tooltips scroll with the mouse wheel
- Press F8 in any inventory to open the settings, or edit `config/astra_tooltips.json`

Fabric needs [Fabric API](https://modrinth.com/mod/fabric-api). NeoForge needs nothing else.

Build with `./gradlew build` inside `fabric/` or `neoforge/` (Java 25). Shared code is in `common/`.

## License

[PolyForm Noncommercial 1.0.0](LICENSE.md). You can fork, change and share it for free, but you can't make money from it. Modpacks can include the official files, even if the pack earns rewards. Keep the copyright notice when you share it.
