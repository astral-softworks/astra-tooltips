package dev.astra.tooltips;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** A look written as one line of text, to hand to someone else. Only how cards look travels, not how the mod behaves. */
final class Share {

    private static final String PREFIX = "astra1:";
    private static final int LONGEST = 20_000;
    private static final int LARGEST = 100_000;
    private static final List<String> LOOK = List.of("theme", "icon", "preview", "popup", "vanillaItem", "statIcons", "flat", "separate",
            "vanillaView", "hideRarity", "glow", "sparkles", "rays", "shimmer", "wavy", "enchantEffects", "effects", "opacity", "opacities",
            "amount", "colors", "cozyColors", "cozyBuddy", "cozyFloaties", "cozyRound", "cozyStitched", "cozyShine", "cozyRing",
            "cozyShadow", "cozyHeart");
    // A drawn buddy goes along only while it is the one on the card, so that any other code leaves yours alone.
    private static final List<String> DRAWING = List.of("cozyDrawing", "cozyPaints");

    private Share() {}

    static String code(Config config) {
        var all = Config.GSON.toJsonTree(config).getAsJsonObject();
        var shared = new JsonObject();
        for (var key : LOOK) if (all.has(key)) shared.add(key, all.get(key));
        if (config.cozyBuddy == Cozy.Buddy.CUSTOM) {
            CozyArt.drawing(config);
            all = Config.GSON.toJsonTree(config).getAsJsonObject();
            for (var key : DRAWING) if (all.has(key)) shared.add(key, all.get(key));
        }
        var bytes = new ByteArrayOutputStream();
        try (var zip = new GZIPOutputStream(bytes)) {
            zip.write(shared.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
    }

    /** Takes on the look in a code. False, with nothing changed, for anything that isn't one. */
    static boolean apply(String code) {
        if (code == null) return false;
        code = code.replaceAll("\\s", "");
        if (!code.startsWith(PREFIX) || code.length() > LONGEST) return false;
        try (var zip = new GZIPInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(code.substring(PREFIX.length()))))) {
            var bytes = zip.readNBytes(LARGEST);
            var shared = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!shared.has("theme")) return false;
            var mine = Config.GSON.toJsonTree(Config.get()).getAsJsonObject();
            for (var key : LOOK) {
                mine.remove(key);
                if (shared.has(key)) mine.add(key, shared.get(key));
            }
            for (var key : DRAWING) if (shared.has(key)) mine.add(key, shared.get(key));
            Config.replace(Config.GSON.fromJson(mine, Config.class));
            return true;
        } catch (IOException | RuntimeException broken) {
            return false;
        }
    }
}
