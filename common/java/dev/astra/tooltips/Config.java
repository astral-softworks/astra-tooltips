package dev.astra.tooltips;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Config {

    static final Logger LOGGER = LoggerFactory.getLogger("Astra Tooltips");
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    public TooltipTheme theme = TooltipTheme.ASTRA;
    public boolean animation = true;
    public boolean icon = true;
    public boolean preview = true;
    public boolean popup = true;
    public boolean vanillaItem = false;
    public boolean statIcons = true;
    public boolean flat = false;
    public boolean separate = false;
    public boolean enabled = true;
    public boolean reactions = true;
    public boolean jojo = true;
    public boolean containers = true;
    public boolean foodInfo = true;
    public List<String> cozyDrawing;
    public Map<String, String> cozyPaints;
    public boolean reveal = true;
    public boolean compare = true;
    public boolean lootBeams = true;
    public boolean jadeLook = true;
    public boolean hotbar = true;
    public HideRarity hideRarity = HideRarity.NOTHING;
    public float maxHeight = 0.5f;
    public boolean glow = true;
    public boolean sparkles = true;
    public boolean rays = true;
    public boolean shimmer = true;
    public boolean wavy = true;
    public boolean enchantEffects = true;
    public float opacity = 1f;
    public float amount = 1f;
    public int settingsKey = 297;
    public Cozy.Buddy cozyBuddy = Cozy.Buddy.CAT;
    public Cozy.Bits cozyFloaties = Cozy.Bits.NONE;
    public boolean cozyRound = true;
    public boolean cozyStitched = false;
    public boolean cozyShine = false;
    public boolean cozyRing = false;
    public boolean cozyShadow = false;
    public boolean cozyHeart = false;
    public Map<String, String> cozyColors = Cozy.Palette.COCOA.colors();
    public Map<String, String> colors = new LinkedHashMap<>();
    public Map<String, Boolean> effects = new LinkedHashMap<>();
    public Map<String, Float> opacities = new LinkedHashMap<>();
    public View vanillaView;

    public enum View {
        MODEL("3D"),
        SPLIT("3D split"),
        FLAT("2D"),
        OFF("Off");

        public final String title;

        View(String title) {
            this.title = title;
        }
    }

    public enum HideRarity {
        NOTHING("Shown"),
        ITEMS("Hidden on items"),
        BLOCKS("Hidden on blocks"),
        BOTH("Hidden");

        public final String title;

        HideRarity(String title) {
            this.title = title;
        }

        boolean hides(boolean block) {
            return this == BOTH || this == (block ? BLOCKS : ITEMS);
        }
    }

    public static Config get() {
        if (instance == null) instance = load();
        return instance;
    }

    public int color(Tier tier) {
        var hex = colors.get(key(tier));
        if (hex != null && hex.matches("#?[0-9a-fA-F]{6}")) return Integer.parseInt(hex.replace("#", ""), 16);
        return theme.color(tier);
    }

    public int color(Cozy.Part part) {
        var hex = cozyColors.get(part.id());
        if (hex != null && hex.matches("#?[0-9a-fA-F]{6}")) return Integer.parseInt(hex.replace("#", ""), 16);
        return Cozy.Palette.COCOA.color(part);
    }

    public float opacity() {
        var chosen = opacities.get(themeKey());
        if (chosen != null) return chosen;
        return theme == TooltipTheme.JADE ? 0.7f : opacity;
    }

    public void opacity(float value) {
        opacities.put(themeKey(), value);
    }

    public View view() {
        if (theme == TooltipTheme.VANILLA) {
            if (vanillaView != null) return vanillaView;
            if (!preview) return View.OFF;
            if (vanillaItem) return flat ? View.FLAT : View.MODEL;
            return !flat && separate ? View.SPLIT : View.OFF;
        }
        return !preview || flat ? View.OFF : separate ? View.SPLIT : View.MODEL;
    }

    public void view(View view) {
        if (theme == TooltipTheme.VANILLA) {
            vanillaView = view;
            return;
        }
        preview = view != View.OFF;
        flat = false;
        separate = view == View.SPLIT;
    }

    private String themeKey() {
        return theme.name().toLowerCase(Locale.ROOT);
    }

    public String key(Tier tier) {
        return theme.name().toLowerCase(Locale.ROOT) + "." + tier.id();
    }

    public boolean has(TooltipEffect effect) {
        var chosen = effects.get(key(effect));
        if (chosen != null) return chosen;
        boolean before = switch (effect) {
            case GLOW -> glow;
            case WAVES -> true;
            case SPARKLES -> sparkles;
            case RAYS -> rays;
            case SHIMMER -> shimmer;
        };
        return before && effect.builtInto(theme);
    }

    public void set(TooltipEffect effect, boolean on) {
        effects.put(key(effect), on);
    }

    private String key(TooltipEffect effect) {
        return theme.name().toLowerCase(Locale.ROOT) + "." + effect.id();
    }

    public void save() {
        try {
            Files.createDirectories(getPath().getParent());
            Files.writeString(getPath(), GSON.toJson(this));
        } catch (IOException e) {
            LOGGER.error("Could not save {}", getPath(), e);
        }
    }

    private static Config load() {
        if (Files.exists(getPath())) {
            try {
                var config = GSON.fromJson(Files.readString(getPath()), Config.class);
                if (config != null) return config.validate();
            } catch (IOException | JsonParseException e) {
                LOGGER.error("Could not read {}, using the defaults", getPath(), e);
                return new Config();
            }
        }
        var config = new Config();
        config.save();
        return config;
    }

    static void replace(Config other) {
        instance = other.validate();
        instance.save();
    }

    private Config validate() {
        if (theme == null) theme = TooltipTheme.ASTRA;
        if (colors == null) colors = new LinkedHashMap<>();
        if (effects == null) effects = new LinkedHashMap<>();
        opacity = Math.clamp(opacity, 0.2f, 1f);
        if (opacities == null) opacities = new LinkedHashMap<>();
        opacities.values().removeIf(v -> v == null);
        opacities.replaceAll((theme, v) -> Math.clamp(v, 0.2f, 1f));
        amount = Math.clamp(amount, 0f, 2f);
        maxHeight = Math.clamp(maxHeight, 0.3f, 1f);
        if (hideRarity == null) hideRarity = HideRarity.NOTHING;
        if (cozyBuddy == null) cozyBuddy = Cozy.Buddy.CAT;
        if (cozyFloaties == null) cozyFloaties = Cozy.Bits.NONE;
        if (cozyColors == null) cozyColors = new LinkedHashMap<>();
        cozyColors.remove("capybara");
        cozyColors.values().removeIf(v -> v == null);
        effects.values().removeIf(v -> v == null);
        var palette = Cozy.Palette.COCOA;
        for (var option : Cozy.Palette.values()) {
            var colors = option.colors();
            if (cozyColors.entrySet().stream().allMatch(v -> v.getValue().equalsIgnoreCase(colors.get(v.getKey())))) {
                palette = option;
                break;
            }
        }
        palette.colors().forEach(cozyColors::putIfAbsent);
        return this;
    }

    private static Path getPath() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/astra_tooltips.json");
    }
}
