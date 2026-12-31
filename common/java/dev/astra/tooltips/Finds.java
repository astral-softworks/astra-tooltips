package dev.astra.tooltips;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/** The rare items that have been looked at before, so each gets its reveal only once. */
public final class Finds {

    private static Set<String> found;

    private Finds() {}

    /** True the first time a rare item is asked about. */
    static boolean first(ItemStack stack) {
        var kind = Kind.of(stack);
        if (stack.isEmpty() || kind == Kind.COMMON || kind == Kind.UNCOMMON) return false;
        if (!all().add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) return false;
        save();
        return true;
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
