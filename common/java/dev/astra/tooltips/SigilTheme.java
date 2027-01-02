package dev.astra.tooltips;

import dev.astra.tooltips.mixin.gui.ClientTextTooltipAccessor;
import dev.astra.tooltips.mixin.gui.GuiGraphicsExtractorAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

final class SigilTheme {

    private enum Mood {
        COMMON(0xC4DAD6, 0x46585C, 0xE6D6A4, 0x131D21),
        UNCOMMON(0x9BE070, 0x2E5A3A, 0xE2F7A8, 0x10211A),
        RARE(0x92CAFF, 0x2B3C9C, 0xAEEBFF, 0x0F1B36),
        EPIC(0xB896FF, 0x55266E, 0xFFBCE2, 0x1A1230),
        ANCIENT(0xF2A880, 0x6C2739, 0xFFD38E, 0x2A1416),
        LEGENDARY(0xFFDD80, 0x8C4B17, 0xFFF1B4, 0x2A1D0D),
        CURSED(0xF2727A, 0x5A183A, 0xFFA2A6, 0x250C16),
        FROST(0xDCE8FF, 0x5268B0, 0xB9CBFF, 0x141D34),
        NATURE(0xA9D65E, 0x5E4522, 0xFFE28C, 0x17200D),
        FIRE(0xFFB762, 0x8C2F13, 0xFFDE78, 0x2D140C),
        WATER(0x88DEEC, 0x1F4E94, 0xA8F4D6, 0x0C2136);

        final int frame, under, accent, back;

        Mood(int frame, int under, int accent, int back) {
            this.frame = frame;
            this.under = under;
            this.accent = accent;
            this.back = back;
        }

        static Mood of(ItemElement element, Tier tier) {
            return tier.ordinal() >= Tier.EPIC.ordinal() ? valueOf(tier.name()) : switch (element) {
                case FROST -> FROST;
                case NATURE -> NATURE;
                case FIRE -> FIRE;
                case WATER -> WATER;
                default -> valueOf(tier.name());
            };
        }
    }

    private static final Set<ChatFormatting> PLAIN = Set.of(ChatFormatting.WHITE, ChatFormatting.GRAY, ChatFormatting.BLUE,
            ChatFormatting.DARK_GREEN, ChatFormatting.DARK_PURPLE);
    private static final Pattern STAT = Pattern.compile("\\s*[+-]?\\d[\\d.,]*%? .*");

    private static final String[] GEM = {"....#....", "...#o#...", "..#owo#..", "###ooo###", "..#uou#..", "...#u#...", "....#...."};
    private static final String[] LEAF = {"......##.", "...#####.", "..##o###.", ".##o###..", ".#o###...", ".o##.....", "u........"};
    private static final String[] FLAME = {"....#....", "...##....", "...###.#.", "..##o###.", ".##ooo##.", ".##owo##.", "..#####.."};
    private static final String[] SNOW = {"....o....", "..#.o.#..", "...#o#...", ".ooowooo.", "...#o#...", "..#.o.#..", "....o...."};
    private static final String[] DROP = {"....#....", "....#....", "...###...", "..#w###..", ".#wo####.", ".#oo###u.", "..###uu.."};
    private static final String[] EYE = {".........", "..#####..", ".#uuuuu#.", "#uuowouu#", ".#uuuuu#.", "..#####..", "........."};

    private static final int CUT = 3;

    private SigilTheme() {
    }

    static int getColor(ItemStack stack, Tier tier) {
        if (Config.get().theme != TooltipTheme.SIGIL) return Config.get().color(tier);
        var mood = Mood.of(ItemElement.of(stack), tier);
        return mood.name().equals(tier.name()) ? Config.get().color(tier) : mood.frame;
    }

    static void drawCard(GuiMesh mesh, ItemElement element, Tier tier, int color, int x, int y, float width, float height, boolean plain,
            int panel, float time) {
        var mood = Mood.of(element, tier);
        int foot = mix(mood.back, 0x020305, 0.78f);
        for (int i = 0; i < CUT; i++) {
            mesh.fillRect(x + CUT - i, y + i, x + width - CUT + i, y + i + 1, argb(mood.back, panel));
            mesh.fillRect(x + CUT - i, y + height - 1 - i, x + width - CUT + i, y + height - i, argb(foot, panel));
        }
        mesh.fillVerticalGradient(x, y + CUT, x + width, y + height - CUT, argb(mood.back, panel), argb(foot, panel));
        if (!plain && width > 60 && height > 30) drawScene(mesh, mood, color, x + 2, y + 2, Math.round(width) - 4, Math.round(height) - 4,
                time);
        drawFrame(mesh, x + 1, y + 1, width - 2, height - 2, argb(mood.under, 255));
        drawFrame(mesh, x, y, width, height, argb(color, 255));
        if (width < 36) return;
        var crest = switch (mood) {
            case NATURE -> LEAF;
            case FROST -> SNOW;
            case FIRE -> FLAME;
            case WATER -> DROP;
            case CURSED -> EYE;
            default -> GEM;
        };
        float middle = x + TooltipManager.snapToPixel((width - 1) / 2);
        mesh.fillRect(middle - 7, y, middle + 8, y + 2, argb(mood.back, 255));
        drawPattern(mesh, crest, middle - 4, y - 3, color, mood.accent, mood.under);
        int line = argb(mix(mood.under, color, 0.35f), 255);
        for (int side = 0; side < 4; side++) {
            boolean far = side % 2 == 1, low = side > 1;
            float bx = far ? x + width - 5 : x + 4, by = low ? y + height - 5 : y + 4;
            mesh.fillRect(far ? bx - 7 : bx + 2, by, far ? bx - 1 : bx + 8, by + 1, line);
            mesh.fillRect(bx, low ? by - 7 : by + 2, bx + 1, low ? by - 1 : by + 8, line);
            drawDot(mesh, bx, by, argb(mood.accent, 255));
        }
    }

    private static void drawScene(GuiMesh mesh, Mood mood, int color, int x, int y, int width, int height, float time) {
        switch (mood) {
            case COMMON -> drawMotes(mesh, mood.accent, x, y, width, height, 1800, 3, time, 90);
            case UNCOMMON -> {
                drawSeal(mesh, color, x, y, width, height, 1, time);
                drawMotes(mesh, mood.accent, x, y, width, height, 2000, 5, time, 100);
            }
            case RARE -> drawConstellation(mesh, color, x, y, width, height, time);
            case EPIC -> {
                drawSeal(mesh, color, x, y, width, height, 2, time);
                drawMotes(mesh, mood.accent, x, y, width, height, 1700, 4, time, 130);
            }
            case LEGENDARY -> {
                drawSeal(mesh, color, x, y, width, height, 3, time);
                drawMotes(mesh, mood.accent, x, y, width, height, 1400, 5, time, 150);
            }
            case ANCIENT, FIRE -> {
                if (mood == Mood.ANCIENT) drawSeal(mesh, color, x, y, width, height, 2, time);
                int glow = mood == Mood.FIRE ? 0xFF6A1E : 0xB0402C;
                mesh.fillVerticalGradient(x, y + height * 0.55f, x + width, y + height, argb(glow, 0),
                        argb(glow, 46 + (int) (8 * Mth.sin(time * 2.3f))));
                drawMotes(mesh, mood.accent, x, y, width, height, 600, 11, time, 190);
            }
            case CURSED -> {
                mesh.fillVerticalGradient(x, y + height * 0.5f, x + width, y + height, argb(0x8A1030, 0), argb(0x8A1030, 60));
                drawMotes(mesh, color, x, y, width, height, 1500, 7, time, 120);
            }
            case FROST -> drawFrost(mesh, x, y, width, height, time);
            case NATURE -> drawMeadow(mesh, mood.accent, x, y, width, height, time);
            case WATER -> drawWater(mesh, x, y, width, height, time);
        }
    }

    private static void drawMotes(GuiMesh mesh, int color, int x, int y, int width, int height, int share, float speed, float time,
            int alpha) {
        ElementEffects.drawDrifting(share, speed, false, 2, time, width - 8, height, (i, px, py, fade) -> {
            int at = x + 4 + px + Math.round(Mth.sin(time * (0.5f + noise(i, 4)) + i) * 3);
            mesh.fillRect(at, y + py, at + 1, y + py + (i % 3 == 0 ? 1 : 2),
                    argb(color, (int) (alpha * fade * (0.55f + 0.45f * Mth.sin(time * 3 + i * 2)))));
        });
    }

    private static void drawSeal(GuiMesh mesh, int color, int x, int y, int width, int height, int squares, float time) {
        int radius = Mth.clamp(Math.round(height * 0.62f), 24, 56);
        drawSeal(mesh, color, x + width - radius / 2, y + height / 2, radius, x, y, width, height, squares, time);
    }

    static void drawModelBackground(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int width, int height, int color,
            float alpha) {
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 5, y - 5, width + 10, height + 10), alpha);
        int radius = Math.min(width / 2 + 3, height / 2 + 3);
        drawSeal(mesh, color, x + width / 2, y + height / 2, radius, x - 5, y - 5, width + 10, height + 10,
                1 + Math.min(2, Tier.of(stack).ordinal() / 2), getSeconds());
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    private static void drawSeal(GuiMesh mesh, int color, int cx, int cy, int radius, int x, int y, int width, int height, int squares,
            float time) {
        for (int ring : new int[]{radius, radius - 3, radius * 2 / 3}) {
            int count = Math.round(ring * 5.66f);
            for (int i = 0; i < count; i++) {
                float angle = i * Mth.TWO_PI / count;
                float lit = Math.max(0, 1 - Mth.frac(angle / Mth.TWO_PI - time * 0.08f) * 4);
                fillClipped(mesh, cx + Mth.cos(angle) * ring, cy + Mth.sin(angle) * ring, x, y, width, height,
                        argb(color, (int) (30 + 60 * lit)));
            }
        }
        for (int i = 0; i < 24; i++) {
            float angle = i * Mth.TWO_PI / 24 + time * 0.05f;
            for (int d = radius * 2 / 3 + 2; d < radius * 2 / 3 + (i % 3 == 0 ? 7 : 4); d++) fillClipped(mesh, cx + Mth.cos(angle) * d,
                    cy + Mth.sin(angle) * d, x, y, width, height, argb(color, 48));
        }
        for (int i = 0; i < squares; i++) {
            float turn = i * Mth.HALF_PI / squares + time * (i % 2 == 0 ? 0.07f : -0.07f);
            int reach = radius * 2 / 3;
            for (int side = 0; side < 4; side++) {
                float a = turn + side * Mth.HALF_PI, b = a + Mth.HALF_PI;
                for (int step = 0; step < reach; step++) {
                    float along = step / (float) reach;
                    fillClipped(mesh, cx + Mth.lerp(along, Mth.cos(a), Mth.cos(b)) * reach,
                            cy + Mth.lerp(along, Mth.sin(a), Mth.sin(b)) * reach, x, y, width, height, argb(color, 42));
                }
            }
        }
    }

    private static void fillClipped(GuiMesh mesh, float px, float py, int x, int y, int width, int height, int color) {
        int ix = Math.round(px), iy = Math.round(py);
        if (ix >= x && iy >= y && ix < x + width && iy < y + height) drawDot(mesh, ix, iy, color);
    }

    private static void drawStar(GuiMesh mesh, int x, int y, int color, float open) {
        int arm = open > 0.6f ? 2 : open > 0.25f ? 1 : 0;
        drawCross(mesh, x, y, arm, argb(color, (int) (110 * open)));
        mesh.fillRect(x, y, x + 1, y + 1, argb(mix(color, 0xFFFFFF, 0.5f), (int) (150 * open)));
    }

    private static void drawConstellation(GuiMesh mesh, int color, int x, int y, int width, int height, float time) {
        int px = 0, py = 0;
        for (int i = 0; 20 + i * 24 < width; i++) {
            int nx = x + 8 + i * 24 + Math.round(12 * noise(i, 13) + Mth.sin(time * 0.3f + i) * 2);
            int ny = y + 8 + Math.round((height - 16) * noise(i, 14) + Mth.cos(time * 0.25f + i * 2) * 2);
            if (i > 0) {
                int steps = Math.max(Math.abs(nx - px), Math.abs(ny - py));
                float run = Mth.frac(time * 0.12f) * 10 - i;
                for (int s = 4; s < steps - 3; s++) {
                    float along = s / (float) steps, lit = Math.max(0, 1 - Math.abs(along - run) * 3);
                    int lx = Math.round(Mth.lerp(along, px, nx)), ly = Math.round(Mth.lerp(along, py, ny));
                    drawDot(mesh, lx, ly, argb(color, (int) (36 + 90 * lit)));
                }
            }
            drawStar(mesh, nx, ny, color, 0.7f + 0.3f * Mth.sin(time * 1.6f + i * 1.9f));
            px = nx;
            py = ny;
        }
    }

    private static void drawFrost(GuiMesh mesh, int x, int y, int width, int height, float time) {
        ElementEffects.drawDrifting(500, 6, true, 2, time, width - 6, height, (i, px, py, fade) -> {
            int near = i % 3, size = near == 2 ? 2 : 1, at = x + 2 + Math.max(0, px + Math.round(Mth.sin(time * 0.6f + i) * 4));
            mesh.fillRect(at, y + py, at + size, y + py + size, argb(0xDCE8FF, (int) ((55 + near * 35) * fade)));
        });
        for (int column = 0; column < width; column++) {
            int deep = Math.round(3.5f + 1.8f * Mth.sin(column * 0.07f + 1) + 1.2f * Mth.sin(column * 0.19f));
            mesh.fillRect(x + column, y + height - deep, x + column + 1, y + height, argb(0x8FA6DC, 70));
            drawDot(mesh, x + column, y + height - deep, argb(0xE6EEFF, 120));
        }
    }

    private static void drawMeadow(GuiMesh mesh, int accent, int x, int y, int width, int height, float time) {
        for (int i = 0, at = 1; at < width - 2; i++) {
            int tall = 4 + (int) (noise(i, 20) * noise(i, 21) * Math.min(16, height * 0.35f));
            float wind = Mth.sin(time * 0.9f - at * 0.045f) * 0.5f + 0.5f;
            int px = at, shade = mix(0x3C6A24, 0x86B23C, noise(i, 22));
            for (int row = 0; row < tall; row++) {
                px = Mth.clamp(at + Math.round(row * row / (float) tall * 0.35f * wind), 0, width - 1);
                drawDot(mesh, x + px, y + height - 1 - row, argb(shade, 130));
            }
            if (tall > 10) drawCross(mesh, x + Mth.clamp(px, 1, width - 2), y + height - 1 - tall, 1, argb(accent, 125));
            at += 2 + (int) (noise(i, 23) * 3);
        }
        drawMotes(mesh, accent, x, y, width, height, 2000, 4, time, 130);
    }

    private static void drawWater(GuiMesh mesh, int x, int y, int width, int height, float time) {
        for (int band = 0; band < 3; band++) {
            for (int column = 0; column < width; column++) {
                float wave = Mth.sin(column * 0.09f + time * (0.8f + band * 0.3f) + band * 2)
                        + Mth.sin(column * 0.043f - time * 0.6f + band);
                int py = y + 5 + band * 7 + Math.round(wave * 1.6f);
                if (py < y + height) mesh.fillRect(x + column, py, x + column + 1, py + 1, argb(0x6FC8E8, 62 - band * 17));
            }
        }
        ElementEffects.drawDrifting(1500, 9, false, 5, time, width - 9, height, (i, px, py, fade) -> {
            int size = 2 + i % 3, left = x + 4 + Math.max(0, px + Math.round(Mth.sin(time * 1.3f + i) * 2)), top = y + py;
            int ring = argb(0x7FD4F0, (int) (125 * fade));
            mesh.fillRect(left + 1, top, left + size, top + 1, ring);
            mesh.fillRect(left + 1, top + size, left + size, top + size + 1, ring);
            mesh.fillRect(left, top + 1, left + 1, top + size, ring);
            mesh.fillRect(left + size, top + 1, left + size + 1, top + size, ring);
        });
    }

    static void drawLetters(GuiGraphicsExtractor graphics, ItemElement element, Tier tier, float left, float top, float right, float bottom,
            float alpha, float time) {
        var mood = Mood.of(element, tier);
        if (mood != Mood.ANCIENT && mood != Mood.CURSED) return;
        float height = bottom - top;
        ElementEffects.drawDrifting(2200, 4, false, 8, time, right - left - 14, height, (i, px, py, fade) -> {
            var name = mood == Mood.ANCIENT ? "sga_" + (char) ('a' + (int) (noise(i, 26) * 26)) : "soul_" + (int) ((1 - py / height) * 10);
            graphics.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/particle/" + name + ".png"),
                    Math.round(left) + 4 + px, Math.round(top) + py, 0, 0, 8, 8, 8, 8,
                            argb(mood == Mood.ANCIENT ? mood.frame : 0xFF8A94, (int) (100 * fade * alpha)));
        });
    }

    static void drawSlot(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int color, float alpha) {
        var tier = Tier.of(stack);
        var mood = Mood.of(ItemElement.of(stack), tier);
        float time = getSeconds();
        int cx = x + 12, cy = y + 12;
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x - 9, y - 9, 43, 43), alpha);
        for (int row = -12; row <= 12; row++) {
            int half = Math.round(Mth.sqrt(12.3f * 12.3f - row * row));
            mesh.fillRect(cx - half, cy + row, cx + half + 1, cy + row + 1, argb(color, 255));
        }
        for (int row = -11; row <= 11; row++) {
            int half = Math.round(Mth.sqrt(11.3f * 11.3f - row * row));
            mesh.fillRect(cx - half, cy + row, cx + half + 1, cy + row + 1, argb(mix(mood.back, color, 0.08f + (row + 11) * 0.005f), 255));
        }
        for (int i = 0; i < 22; i++) {
            float angle = time * 0.9f - i * 0.07f;
            drawDot(mesh, cx + Math.round(Mth.cos(angle) * 15), cy + Math.round(Mth.sin(angle) * 15), argb(color, 190 - i * 8));
        }
        int lit = tier == Tier.CURSED ? 0 : tier.ordinal() + 1;
        for (int i = 0; i < 6; i++) {
            float angle = i * Mth.TWO_PI / 6 - Mth.HALF_PI;
            int px = cx + Math.round(Mth.cos(angle) * 15), py = cy + Math.round(Mth.sin(angle) * 15);
            drawCross(mesh, px, py, 1, argb(i < lit ? mood.accent : mood.under, 255));
            if (i < lit) drawDot(mesh, px, py, argb(0xFFFFFF, 255));
        }
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    static void drawTag(GuiGraphicsExtractor graphics, Font font, ItemStack stack, Component label, int x, int y) {
        var mood = Mood.of(ItemElement.of(stack), Tier.of(stack));
        int back = TooltipManager.applyAlpha(0xFF000000 | mix(mood.back, mood.under, 0.6f)), end = x + font.width(label) + 7;
        graphics.fill(x, y, x + 1, y + 10, TooltipManager.applyAlpha(0xFF000000 | mood.accent));
        graphics.fill(x + 1, y, end, y + 10, back);
        for (int row = 0; row < 10; row++) graphics.fill(end, y + row, end + (row < 5 ? 5 - row : row - 4), y + row + 1, back);
        graphics.text(font, label, x + 4, y + 1, TooltipManager.applyAlpha(0xFF000000 | mood.accent));
    }

    static void drawDivider(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int width, float level, int color, float alpha) {
        var mood = Mood.of(ItemElement.of(stack), Tier.of(stack));
        var mesh = new GuiMesh(graphics.pose(), new ScreenRectangle(x, y - 2, width, 5), alpha);
        int from = x + 7, line = mix(mood.back, color, 0.6f);
        if (level < 1) {
            mesh.fillRect(from, y, x + width, y + 1, argb(mix(mood.back, color, 0.2f), 255));
            mesh.fillRect(from, y, from + Math.max(1, Math.round((width - 7) * level)), y + 1,
                    argb(level > 0.5f ? line : Mth.hsvToRgb(level / 3, 0.65f, 0.95f) & 0xFFFFFF, 255));
        } else mesh.fillHorizontalGradient(from, y, x + width, y + 1, argb(line, 255), argb(line, 0));
        drawCross(mesh, x + 2, y, 2, argb(line, 255));
        mesh.fillRect(x + 1, y - 1, x + 4, y + 2, argb(mood.accent, 255));
        ((GuiGraphicsExtractorAccessor) graphics).astra$state().addGuiElement(mesh);
    }

    static List<ClientTooltipComponent> styleLines(List<ClientTooltipComponent> lines, ItemStack stack, Font font) {
        int shade = getColor(stack, Tier.of(stack));
        var result = new ArrayList<ClientTooltipComponent>();
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i);
            if (!(line instanceof ClientTextTooltip text)) result.add(line);
            else if (line.getWidth(font) > 0) result.add(new SigilLine(recolor(text, shade)));
            else if (!result.isEmpty() && i < lines.size() - 1 && !(result.getLast() instanceof DividerLine)) result.add(new DividerLine());
        }
        return result;
    }

    private static ClientTooltipComponent recolor(ClientTextTooltip line, int shade) {
        boolean stat = STAT.matcher(TooltipTags.getText(line)).matches();
        int number = mix(shade, 0xFFFFFF, 0.25f);
        var text = Component.empty();
        boolean[] past = {false};
        ((ClientTextTooltipAccessor) line).astra$text().accept((index, style, point) -> {
            var color = style.getColor();
            boolean plain = color == null || PLAIN.stream().anyMatch(v -> color.equals(TextColor.fromLegacyFormat(v)));
            boolean digit = Character.isDigit(point) || point == '.' || point == ',';
            if (point == ' ' && index > 0) past[0] = true;
            var ink = !plain ? style : style.withItalic(false).withColor(stat && digit && !past[0] ? number : 0xE2EAE8);
            text.append(Component.literal(Character.toString(point)).withStyle(ink));
            return true;
        });
        return ClientTooltipComponent.create(text.getVisualOrderText());
    }

    private record SigilLine(ClientTooltipComponent text) implements ClientTooltipComponent {
        @Override
        public int getHeight(Font font) {
            return text.getHeight(font) + 2;
        }

        @Override
        public int getWidth(Font font) {
            return text.getWidth(font);
        }

        @Override
        public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
            text.extractText(graphics, font, x, y);
        }
    }

    record DividerLine() implements ClientTooltipComponent {
        @Override
        public int getHeight(Font font) {
            return 11;
        }

        @Override
        public int getWidth(Font font) {
            return 0;
        }
    }

    private static void drawPattern(GuiMesh mesh, String[] rows, float x, float y, int color, int accent, int under) {
        for (int row = 0; row < rows.length; row++) {
            for (int i = 0; i < rows[row].length(); i++) {
                int ink = switch (rows[row].charAt(i)) {
                    case '#' -> color;
                    case 'o' -> accent;
                    case 'u' -> under;
                    case 'w' -> 0xFFFFFF;
                    default -> -1;
                };
                if (ink >= 0) drawDot(mesh, x + i, y + row, argb(ink, 255));
            }
        }
    }

    private static void drawDot(GuiMesh mesh, float x, float y, int color) {
        mesh.fillRect(x, y, x + 1, y + 1, color);
    }

    private static void drawCross(GuiMesh mesh, int x, int y, int arm, int color) {
        mesh.fillRect(x - arm, y, x + arm + 1, y + 1, color);
        mesh.fillRect(x, y - arm, x + 1, y, color);
        mesh.fillRect(x, y + 1, x + 1, y + arm + 1, color);
    }

    private static void drawFrame(GuiMesh mesh, int x, int y, float width, float height, int color) {
        mesh.fillRect(x + CUT, y, x + width - CUT, y + 1, color);
        mesh.fillRect(x + CUT, y + height - 1, x + width - CUT, y + height, color);
        mesh.fillRect(x, y + CUT, x + 1, y + height - CUT, color);
        mesh.fillRect(x + width - 1, y + CUT, x + width, y + height - CUT, color);
        for (int i = 1; i < CUT; i++) {
            drawDot(mesh, x + i, y + CUT - i, color);
            drawDot(mesh, x + width - 1 - i, y + CUT - i, color);
            drawDot(mesh, x + i, y + height - 1 - CUT + i, color);
            drawDot(mesh, x + width - 1 - i, y + height - 1 - CUT + i, color);
        }
    }

    private static float getSeconds() {
        return Config.get().animation ? TooltipManager.getTime() % 6283185 / 1000f : 0;
    }

    private static float noise(int seed, int salt) {
        return Mth.frac(Mth.sin(seed * 12.9898f + salt * 78.233f) * 43758.547f);
    }

    private static int argb(int rgb, int alpha) {
        return TooltipRenderer.argb(rgb, Mth.clamp(alpha, 0, 255));
    }

    private static int mix(int from, int to, float delta) {
        return TooltipRenderer.mix(from, to, delta);
    }
}
