package dev.astra.tooltips.neoforge;

import dev.astra.tooltips.SettingsScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = "astra_tooltips", dist = Dist.CLIENT)
public final class AstraNeoForge {

    public AstraNeoForge(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new SettingsScreen(parent));
    }
}
