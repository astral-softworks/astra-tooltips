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

/**
 * The rare items that have been looked at before, so each gets its reveal only once. In each world, and each
 * set of enchantments or name of its own makes a new item: one enchanted book is not the same find as another.
 */
public final class Finds {

    private static Set<String> found;

    private Finds() {}

    /** True the first time a rare item is asked about. */
    static boolean first(ItemStack stack) {
        var kind = Kind.of(stack);
        if (stack.isEmpty() || kind == Kind.COMMON || kind == Kind.UNCOMMON) return false;
        if (!all().add(key(stack))) return false;
        save();
        return true;
    }

    private static String key(ItemStack stack) {
        var key = new StringBuilder(world()).append('|').append(BuiltInRegistries.ITEM.getKey(stack.getItem()));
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

    private static String world() {
        var minecraft = Minecraft.getInstance();
        var own = minecraft.getSingleplayerServer();
        if (own != null) return own.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName().toString();
        var server = minecraft.getCurrentServer();
        return server == null ? "" : server.ip;
    }

    static boolean any() {
        return !all().isEmpty();
    }

    static void forget() {
        all().clear();
        save();
    }

    private static Set<String> all() {
        if (found != null) return found;
        found = new LinkedHashSet<>();
        try {
            if (Files.exists(path())) {
                var saved = new Gson().fromJson(Files.readString(path()), String[].class);
                if (saved != null) found.addAll(Arrays.asList(saved));
            }
        } catch (IOException | JsonParseException e) {
            Config.LOGGER.error("Could not read {}", path(), e);
        }
        return found;
    }

    private static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), new Gson().toJson(found));
        } catch (IOException e) {
            Config.LOGGER.error("Could not save {}", path(), e);
        }
    }

    private static Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/astra_tooltips_found.json");
    }
}
