package dev.astra.tooltips;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class FoundItems {

    private static Set<String> found;

    private FoundItems() {}

    static boolean markFound(ItemStack stack) {
        var tier = Tier.of(stack);
        if (stack.isEmpty() || tier == Tier.COMMON || tier == Tier.UNCOMMON) return false;
        if (!getFound().add(createKey(stack))) return false;
        save();
        return true;
    }

    private static String createKey(ItemStack stack) {
        var key = new StringBuilder(getWorldName()).append('|').append(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        var enchantments = new ArrayList<String>();
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            enchantments.add(entry.getKey().getRegisteredName() + "=" + entry.getIntValue());
        }
        Collections.sort(enchantments);
        for (var enchantment : enchantments) key.append('+').append(enchantment);
        var name = stack.get(DataComponents.CUSTOM_NAME);
        if (name != null) key.append('"').append(name.getString());
        return key.toString();
    }

    private static String getWorldName() {
        var minecraft = Minecraft.getInstance();
        var integratedServer = minecraft.getSingleplayerServer();
        if (integratedServer != null) return integratedServer.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
        var server = minecraft.getCurrentServer();
        return server == null ? "" : server.ip;
    }

    static boolean hasAny() {
        return !getFound().isEmpty();
    }

    static void clear() {
        getFound().clear();
        save();
    }

    private static Set<String> getFound() {
        if (found != null) return found;
        found = new LinkedHashSet<>();
        try {
            if (Files.exists(getPath())) {
                var saved = new Gson().fromJson(Files.readString(getPath()), String[].class);
                if (saved != null) found.addAll(Arrays.asList(saved));
            }
        } catch (IOException | JsonParseException e) {
            Config.LOGGER.error("Could not read {}", getPath(), e);
        }
        return found;
    }

    private static void save() {
        try {
            Files.createDirectories(getPath().getParent());
            Files.writeString(getPath(), new Gson().toJson(found));
        } catch (IOException e) {
            Config.LOGGER.error("Could not save {}", getPath(), e);
        }
    }

    private static Path getPath() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/astra_tooltips_found.json");
    }
}
