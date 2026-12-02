import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.imageio.ImageIO;

/**
 * Generates the placeholder assets of Cosmocraft: the shared GeckoLib cloth model, one texture per armor
 * (UVs always match the model), item icons and the Grand Master skin.
 *
 * Run from the project root:  java tools/GenAssets.java
 * Final art from Blockbench can replace any of these files.
 */
public class GenAssets {
    static final Path ASSETS = Path.of("src/main/resources/assets/cosmocraft");
    static final int TEX = 128;

    // ------------------------------------------------------------------ model

    record Cube(String bone, double ox, double oy, double oz, int sx, int sy, int sz, double inflate, String part) {
        int uvW() { return 2 * (sx + sz); }
        int uvH() { return sy + sz; }
    }

    record Bone(String name, double px, double py, double pz) {}

    static final List<Bone> BONES = List.of(
            new Bone("armorHead", 0, 24, 0),
            new Bone("armorBody", 0, 24, 0),
            new Bone("armorRightArm", -5, 22, 0),
            new Bone("armorLeftArm", 5, 22, 0),
            new Bone("armorRightLeg", -1.9, 12, 0),
            new Bone("armorLeftLeg", 1.9, 12, 0),
            new Bone("armorRightBoot", -1.9, 12, 0),
            new Bone("armorLeftBoot", 1.9, 12, 0));

    static final List<Cube> CUBES = List.of(
            // helmet (tiara, crest, side wings)
            new Cube("armorHead", -4, 28, -4, 8, 2, 8, 0.6, "metal"),
            new Cube("armorHead", -1, 29, -5, 2, 4, 1, 0.15, "accent"),
            new Cube("armorHead", -5.6, 28, -2, 1, 3, 5, 0.1, "trim"),
            new Cube("armorHead", 4.6, 28, -2, 1, 3, 5, 0.1, "trim"),
            // body
            new Cube("armorBody", -4, 17, -2, 8, 7, 4, 0.7, "metal"),
            new Cube("armorBody", -4, 12, -2, 8, 2, 4, 0.5, "trim"),
            new Cube("armorBody", -2, 19, -3.4, 4, 3, 1, 0.0, "accent"),
            // arms
            new Cube("armorRightArm", -9, 21, -3, 5, 4, 6, 0.3, "metal"),
            new Cube("armorRightArm", -8, 12, -2, 4, 5, 4, 0.5, "trim"),
            new Cube("armorLeftArm", 4, 21, -3, 5, 4, 6, 0.3, "metal"),
            new Cube("armorLeftArm", 4, 12, -2, 4, 5, 4, 0.5, "trim"),
            // legs (knee guards)
            new Cube("armorRightLeg", -3.9, 5, -2, 4, 4, 4, 0.5, "metal"),
            new Cube("armorLeftLeg", -0.1, 5, -2, 4, 4, 4, 0.5, "metal"),
            // boots
            new Cube("armorRightBoot", -3.9, 0, -2, 4, 4, 4, 0.45, "metal"),
            new Cube("armorRightBoot", -3.9, 0, -3, 4, 2, 1, 0.45, "trim"),
            new Cube("armorLeftBoot", -0.1, 0, -2, 4, 4, 4, 0.45, "metal"),
            new Cube("armorLeftBoot", -0.1, 0, -3, 4, 2, 1, 0.45, "trim"));

    /** Shelf packing of the box UVs. */
    static int[][] packUvs() {
        int[][] uv = new int[CUBES.size()][2];
        int x = 0, y = 0, rowH = 0;
        for (int i = 0; i < CUBES.size(); i++) {
            Cube c = CUBES.get(i);
            if (x + c.uvW() > TEX) {
                x = 0;
                y += rowH + 1;
                rowH = 0;
            }
            uv[i][0] = x;
            uv[i][1] = y;
            x += c.uvW() + 1;
            rowH = Math.max(rowH, c.uvH());
        }
        if (y + rowH > TEX) {
            throw new IllegalStateException("UVs do not fit");
        }
        return uv;
    }

    static String num(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    static void writeModel(int[][] uv) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"format_version\": \"1.12.0\",\n  \"minecraft:geometry\": [{\n");
        sb.append("    \"description\": {\"identifier\": \"geometry.cosmocraft.cloth\", \"texture_width\": ").append(TEX)
                .append(", \"texture_height\": ").append(TEX)
                .append(", \"visible_bounds_width\": 3, \"visible_bounds_height\": 3.5, \"visible_bounds_offset\": [0, 1.25, 0]},\n");
        sb.append("    \"bones\": [\n");
        for (int b = 0; b < BONES.size(); b++) {
            Bone bone = BONES.get(b);
            sb.append("      {\"name\": \"").append(bone.name()).append("\", \"pivot\": [").append(num(bone.px())).append(", ")
                    .append(num(bone.py())).append(", ").append(num(bone.pz())).append("], \"cubes\": [");
            boolean first = true;
            for (int i = 0; i < CUBES.size(); i++) {
                Cube c = CUBES.get(i);
                if (!c.bone().equals(bone.name())) {
                    continue;
                }
                if (!first) {
                    sb.append(", ");
                }
                first = false;
                sb.append("\n        {\"origin\": [").append(num(c.ox())).append(", ").append(num(c.oy())).append(", ").append(num(c.oz()))
                        .append("], \"size\": [").append(c.sx()).append(", ").append(c.sy()).append(", ").append(c.sz())
                        .append("], \"inflate\": ").append(num(c.inflate()))
                        .append(", \"uv\": [").append(uv[i][0]).append(", ").append(uv[i][1]).append("]}");
            }
            sb.append("\n      ]}").append(b + 1 < BONES.size() ? ",\n" : "\n");
        }
        sb.append("    ]\n  }]\n}\n");
        write(ASSETS.resolve("geo/armor/cloth.geo.json"), sb.toString());
        write(ASSETS.resolve("animations/armor/cloth.animation.json"),
                "{\n  \"format_version\": \"1.8.0\",\n  \"animations\": {\n    \"idle\": {\"loop\": true, \"bones\": {}}\n  },\n  \"geckolib_format_version\": 2\n}\n");
    }

    // ------------------------------------------------------------------ armor textures

    record Palette(String id, int metal, int trim, int accent) {}

    static final List<Palette> PALETTES = List.of(
            new Palette("pegasus", 0xE6EBF2, 0x6FA9D8, 0xD23A3A),
            new Palette("dragon", 0x2FA460, 0x1B6B3E, 0xD8C070),
            new Palette("cygnus", 0xF4FAFF, 0x8CCDEB, 0x4FA8E0),
            new Palette("andromeda", 0xF29AC4, 0xB85D8A, 0xFFF4FA),
            new Palette("phoenix", 0x2C335C, 0xE0A23A, 0xFF7A1A),
            new Palette("aries", 0xF2C94C, 0xB88A1E, 0xB993FF),
            new Palette("taurus", 0xF0C445, 0xB0801A, 0xD04A2A),
            new Palette("gemini", 0xF4CF55, 0xB0861E, 0x7F5BFF),
            new Palette("cancer", 0xEFC650, 0xA87A1A, 0x4A6ACF),
            new Palette("leo", 0xF5CC4E, 0xB8841A, 0xE06A2A),
            new Palette("virgo", 0xF7D664, 0xB89228, 0xE8E0FF),
            new Palette("libra", 0xF2CB52, 0xA8801E, 0x5BD08A),
            new Palette("scorpio", 0xF3C84E, 0xB0801C, 0xE0283A),
            new Palette("sagittarius", 0xF6D25A, 0xB98A22, 0xFFFFFF),
            new Palette("capricorn", 0xF0C850, 0xA87C1C, 0x7FD0FF),
            new Palette("aquarius", 0xF4CE56, 0xAE8420, 0x6FE0FF),
            new Palette("pisces", 0xF6D060, 0xB48A24, 0xFF6FA0),
            new Palette("black_knight", 0x2A2236, 0x4B2E7A, 0x9B5CFF));

    static void writeArmorTextures(int[][] uv) throws IOException {
        for (Palette p : PALETTES) {
            BufferedImage img = new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB);
            Random random = new Random(p.id().hashCode());
            for (int i = 0; i < CUBES.size(); i++) {
                Cube c = CUBES.get(i);
                int base = switch (c.part()) {
                    case "trim" -> p.trim();
                    case "accent" -> p.accent();
                    default -> p.metal();
                };
                paintBox(img, uv[i][0], uv[i][1], c.sx(), c.sy(), c.sz(), base, random, c.part().equals("accent"));
            }
            ImageIO.write(img, "png", file(ASSETS.resolve("textures/armor/" + p.id() + ".png")));
            writeGlowmask(p, uv);
        }
    }

    static void paintBox(BufferedImage img, int u, int v, int w, int h, int d, int base, Random random, boolean gem) {
        // faces: top, bottom, east, front(north), west, back
        face(img, u + d, v, w, d, shade(base, 1.15), random, false);
        face(img, u + d + w, v, w, d, shade(base, 0.7), random, false);
        face(img, u, v + d, d, h, shade(base, 0.9), random, false);
        face(img, u + d, v + d, w, h, base, random, gem);
        face(img, u + d + w, v + d, d, h, shade(base, 0.9), random, false);
        face(img, u + 2 * d + w, v + d, w, h, shade(base, 0.8), random, false);
    }

    static void face(BufferedImage img, int x, int y, int w, int h, int color, Random random, boolean gem) {
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < h; j++) {
                double grad = 1.12 - 0.25 * j / Math.max(1, h - 1);
                double noise = 0.94 + random.nextDouble() * 0.1;
                int c = shade(color, grad * noise);
                boolean edge = i == 0 || j == 0 || i == w - 1 || j == h - 1;
                if (edge && w > 2 && h > 2) {
                    c = shade(color, 0.62);
                }
                if (j == 1 && i > 0 && i < w - 1 && h > 3) {
                    c = shade(color, 1.35); // shine line
                }
                set(img, x + i, y + j, c);
            }
        }
        if (gem && w >= 2 && h >= 2) {
            int cx = x + w / 2, cy = y + h / 2;
            set(img, cx, cy, 0xFFFFFF);
            set(img, cx - 1, cy, shade(color, 1.4));
            set(img, cx, cy - 1, shade(color, 1.4));
        }
    }

    // ------------------------------------------------------------------ items (16x16)

    static void writeItems() throws IOException {
        // urn: grayscale body (tinted with the Cosmo color) + golden overlay
        BufferedImage urn = img16();
        BufferedImage urnOverlay = img16();
        for (int x = 2; x <= 13; x++) {
            for (int y = 5; y <= 14; y++) {
                int g = (int) (150 + 90 * (1 - (y - 5) / 9.0));
                set(urn, x, y, gray(x == 2 || x == 13 || y == 14 ? g - 70 : g));
            }
        }
        for (int x = 1; x <= 14; x++) { // lid
            for (int y = 2; y <= 4; y++) {
                set(urn, x, y, gray(y == 2 ? 235 : 200));
            }
        }
        for (int x = 1; x <= 14; x++) {
            set(urnOverlay, x, 4, 0xE8C766);
            set(urnOverlay, x, 2, 0xFFE08A);
        }
        for (int x = 2; x <= 13; x++) {
            set(urnOverlay, x, 14, 0xB88A1E);
        }
        for (int y = 6; y <= 12; y++) {
            set(urnOverlay, 7, y, 0xE8C766);
            set(urnOverlay, 8, y, 0xFFE08A);
        }
        for (int x = 5; x <= 10; x++) {
            set(urnOverlay, x, 9, 0xE8C766);
        }
        set(urnOverlay, 7, 9, 0xFFFFFF);
        set(urnOverlay, 8, 9, 0xFFFFFF);
        save(urn, "item/urn");
        save(urnOverlay, "item/urn_overlay");

        // destiny stone: purple faceted gem
        BufferedImage stone = img16();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                double dx = (x - 7.5) / 6.0, dy = (y - 7.5) / 7.0;
                if (Math.abs(dx) + Math.abs(dy) <= 1.0) {
                    double light = 1.2 - (x + y) / 30.0;
                    int c = shade(0x9B4DFF, light);
                    if (Math.abs(dx) + Math.abs(dy) > 0.85) {
                        c = 0x3A1470;
                    }
                    set(stone, x, y, c);
                }
            }
        }
        set(stone, 6, 4, 0xFFFFFF);
        set(stone, 5, 5, 0xF0D8FF);
        set(stone, 7, 5, 0xF0D8FF);
        save(stone, "item/destiny_stone");

        // cloth pieces (grayscale, tinted)
        BufferedImage helmet = img16();
        rect(helmet, 2, 6, 13, 8, 220);
        rect(helmet, 7, 2, 8, 6, 245);
        rect(helmet, 1, 4, 2, 8, 190);
        rect(helmet, 13, 4, 14, 8, 190);
        rect(helmet, 4, 9, 11, 10, 160);
        save(helmet, "item/cloth_helmet");

        BufferedImage chest = img16();
        rect(chest, 3, 3, 12, 10, 220);
        rect(chest, 1, 2, 4, 6, 190);
        rect(chest, 11, 2, 14, 6, 190);
        rect(chest, 4, 11, 11, 13, 170);
        rect(chest, 6, 5, 9, 8, 250);
        save(chest, "item/cloth_chestplate");

        BufferedImage legs = img16();
        rect(legs, 3, 2, 12, 4, 200);
        rect(legs, 3, 5, 6, 13, 215);
        rect(legs, 9, 5, 12, 13, 215);
        rect(legs, 3, 8, 6, 9, 250);
        rect(legs, 9, 8, 12, 9, 250);
        save(legs, "item/cloth_leggings");

        BufferedImage boots = img16();
        rect(boots, 2, 5, 6, 12, 215);
        rect(boots, 9, 5, 13, 12, 215);
        rect(boots, 1, 11, 7, 13, 185);
        rect(boots, 8, 11, 14, 13, 185);
        rect(boots, 2, 5, 6, 6, 250);
        rect(boots, 9, 5, 13, 6, 250);
        save(boots, "item/cloth_boots");
    }

    // ------------------------------------------------------------------ Grand Master skin (64x64)

    static void writeMasterSkin() throws IOException {
        BufferedImage s = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        int robe = 0x1B2340, robeDark = 0x11172C, gold = 0xE8C766, goldDark = 0xB88A1E, red = 0x9A1F2B, skin = 0xD9B08C;
        // head (0,0) 8x8x8: golden helmet, dark mask on the face
        box(s, 0, 0, 8, 8, 8, gold);
        fill(s, 8, 8, 16, 16, 0x202028); // face/mask
        fill(s, 9, 11, 11, 12, 0xFFFFFF);
        fill(s, 13, 11, 15, 12, 0xFFFFFF);
        fill(s, 8, 8, 16, 9, goldDark);
        fill(s, 11, 8, 13, 10, red);
        // hat overlay (32,0): crest on top
        fill(s, 43, 0, 45, 8, gold);
        fill(s, 40, 8, 48, 9, goldDark);
        // body (16,16) 8x12x4: robe with gold line and collar
        box(s, 16, 16, 8, 12, 4, robe);
        fill(s, 23, 20, 25, 32, gold);
        fill(s, 20, 20, 28, 22, red);
        fill(s, 20, 30, 28, 31, goldDark);
        // jacket overlay (16,32): long robe border
        fill(s, 20, 44, 28, 48, robeDark);
        // arms (40,16) and (32,48): sleeves with hands
        box(s, 40, 16, 4, 12, 4, robe);
        fill(s, 44, 29, 48, 32, skin);
        fill(s, 40, 28, 56, 29, gold);
        box(s, 32, 48, 4, 12, 4, robe);
        fill(s, 36, 61, 40, 64, skin);
        fill(s, 32, 60, 48, 61, gold);
        // legs (0,16) and (16,48): robe
        box(s, 0, 16, 4, 12, 4, robeDark);
        fill(s, 0, 30, 16, 32, goldDark);
        box(s, 16, 48, 4, 12, 4, robeDark);
        fill(s, 16, 62, 32, 64, goldDark);
        ImageIO.write(s, "png", file(ASSETS.resolve("textures/entity/grand_master.png")));
    }

    /** Sanctuary guard: bronze helmet, red cape and leather tunic. */
    static void writeGuideSkin() throws IOException {
        BufferedImage s = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        int skin = 0xD9A47A, bronze = 0xB8863B, tunic = 0x8A5A2B, red = 0x9E1F1F, leather = 0x5A3A1E;
        box(s, 0, 0, 8, 8, 8, skin);
        fill(s, 0, 0, 32, 8, bronze);           // helmet top and sides
        fill(s, 8, 8, 16, 10, bronze);           // helmet front rim
        fill(s, 9, 11, 11, 12, 0x2A2A40);        // eyes
        fill(s, 13, 11, 15, 12, 0x2A2A40);
        fill(s, 11, 14, 13, 15, 0x7A4A3A);       // mouth
        fill(s, 43, 0, 45, 8, red);              // crest on the hat layer
        box(s, 16, 16, 8, 12, 4, tunic);
        fill(s, 20, 20, 28, 28, bronze);         // breastplate
        fill(s, 20, 28, 28, 30, leather);        // belt
        fill(s, 32, 20, 40, 32, red);            // cape on the back
        box(s, 40, 16, 4, 12, 4, skin);
        fill(s, 40, 20, 56, 23, bronze);         // shoulder guard
        fill(s, 40, 28, 56, 32, leather);        // bracer
        box(s, 32, 48, 4, 12, 4, skin);
        fill(s, 32, 52, 48, 55, bronze);
        fill(s, 32, 60, 48, 64, leather);
        box(s, 0, 16, 4, 12, 4, tunic);
        fill(s, 0, 26, 16, 32, leather);         // boots
        box(s, 16, 48, 4, 12, 4, tunic);
        fill(s, 16, 58, 32, 64, leather);
        ImageIO.write(s, "png", file(ASSETS.resolve("textures/entity/sanctuary_guide.png")));
    }

    /** Generic humanoid skin: head color, face details, tunic, sleeves, pants, boots and an accent. */
    static void humanoid(String name, int skin, int hair, int tunic, int sleeves, int pants, int boots, int accent, boolean hood) throws IOException {
        BufferedImage s = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        java.util.Random random = new java.util.Random(name.hashCode());
        int skinShade = shade(skin, 0.82), hairDark = shade(hair, 0.7);
        boolean beard = name.equals("renegade_soldier") || BEARD.contains(name);
        // ---- head: skin, hair with strands, ears, a face with shading
        box(s, 0, 0, 8, 8, 8, skin);
        fill(s, 0, 0, 32, 8, hair);
        fill(s, 0, 8, 8, 11, hair);
        fill(s, 16, 8, 24, 11, hair);
        fill(s, 24, 8, 32, 14, hair);
        for (int x = 0; x < 32; x += 2) {
            set(s, x, 8 + random.nextInt(2), hairDark);
        }
        fill(s, 1, 11, 3, 13, skinShade);           // ears
        fill(s, 21, 11, 23, 13, skinShade);
        fill(s, 8, 8, 16, 10, hair);                // fringe, uneven
        set(s, 9, 10, hair);
        set(s, 14, 10, hair);
        fill(s, 9, 10, 11, 11, hairDark);           // brows
        fill(s, 13, 10, 15, 11, hairDark);
        set(s, 9, 11, 0xEEEEEE);                    // eyes with white
        set(s, 10, 11, 0x2A2030);
        set(s, 13, 11, 0x2A2030);
        set(s, 14, 11, 0xEEEEEE);
        set(s, 8, 12, skinShade);                   // cheeks shading
        set(s, 15, 12, skinShade);
        set(s, 11, 12, skinShade);                  // nose
        set(s, 12, 12, skinShade);
        fill(s, 11, 14, 13, 15, shade(skin, 0.62)); // mouth
        if (beard) {
            fill(s, 9, 13, 15, 16, shade(hair, 0.9));
            fill(s, 11, 14, 13, 15, shade(skin, 0.55));
            set(s, 10, 13, skin);
            set(s, 13, 13, skin);
            if (name.equals("renegade_soldier")) {
                set(s, 9, 12, 0x8A3A30);            // a scar over the eye
                set(s, 10, 10, 0x8A3A30);
            }
        }
        if (LONG_HAIR.contains(name)) {
            fill(s, 0, 8, 8, 16, hair);             // hair down the sides and the back
            fill(s, 16, 8, 24, 16, hair);
            fill(s, 24, 8, 32, 16, hair);
            for (int x = 0; x < 32; x += 3) {
                fill(s, x, 12, x + 1, 16, hairDark);
            }
            fill(s, 32 + 24, 8, 32 + 32, 16, hair);  // hat layer: the hair falls over the neck
            fill(s, 33, 8, 34, 16, hair);
            fill(s, 32 + 22, 8, 32 + 23, 16, hair);
            fill(s, 8, 8, 16, 10, hair);            // fringe
        }
        if (BEARD.contains(name) && name.equals("villager_elder")) {
            fill(s, 9, 13, 15, 16, 0xE8E8E8);      // the long white beard of the old man
            fill(s, 11, 14, 13, 15, shade(skin, 0.55));
        }
        if (hood) {
            fill(s, 32, 0, 64, 16, 0x00000000);
            fill(s, 40, 0, 48, 8, hair);            // hood on the hat layer
            fill(s, 32, 8, 40, 16, hair);
            fill(s, 48, 8, 64, 16, hair);
            fill(s, 40, 8, 48, 9, hairDark);
            for (int y = 8; y < 16; y += 2) {
                set(s, 33, y, hairDark);
                set(s, 62, y, hairDark);
            }
        }
        // ---- body: tunic with shading and folds, a strap across the chest, belt with buckle
        box(s, 16, 16, 8, 12, 4, tunic);
        for (int y = 20; y < 32; y++) {
            for (int x = 20; x < 28; x++) {
                if ((x + y * 3) % 7 == 0) {
                    set(s, x, y, shade(tunic, 0.85));
                }
            }
            set(s, 20, y, shade(tunic, 0.78));
            set(s, 27, y, shade(tunic, 0.78));
        }
        fill(s, 20, 20, 28, 21, shade(tunic, 0.7));     // collar
        for (int k = 0; k < 8; k++) {                   // strap from the right shoulder to the left hip
            set(s, 20 + k, 21 + k, shade(accent, 0.6));
            set(s, 21 + k, 21 + k, shade(accent, 0.45));
        }
        fill(s, 20, 28, 28, 30, shade(boots, 1.1));      // belt
        fill(s, 23, 28, 25, 30, accent);                // buckle
        fill(s, 32, 28, 40, 30, shade(boots, 1.0));     // belt on the back
        // ---- arms: sleeves with cuffs, hands
        box(s, 40, 16, 4, 12, 4, sleeves);
        fill(s, 40, 26, 56, 28, shade(sleeves, 0.7));
        fill(s, 40, 28, 56, 32, skin);
        fill(s, 44, 31, 48, 32, skinShade);
        box(s, 32, 48, 4, 12, 4, sleeves);
        fill(s, 32, 58, 48, 60, shade(sleeves, 0.7));
        fill(s, 32, 60, 48, 64, skin);
        // ---- legs: pants with a crease, boots with laces
        box(s, 0, 16, 4, 12, 4, pants);
        box(s, 16, 48, 4, 12, 4, pants);
        for (int y = 20; y < 27; y++) {
            set(s, 5, y, shade(pants, 0.8));
            set(s, 21, y + 32, shade(pants, 0.8));
        }
        fill(s, 0, 26, 16, 32, boots);
        fill(s, 16, 58, 32, 64, boots);
        for (int y = 27; y < 31; y += 2) {
            set(s, 5, y, shade(boots, 1.5));
            set(s, 6, y, shade(boots, 1.5));
            set(s, 21, y + 32, shade(boots, 1.5));
            set(s, 22, y + 32, shade(boots, 1.5));
        }
        fill(s, 0, 31, 16, 32, shade(boots, 0.6));
        fill(s, 16, 63, 32, 64, shade(boots, 0.6));
        ImageIO.write(s, "png", file(ASSETS.resolve("textures/entity/" + name + ".png")));
    }

    static final java.util.Set<String> BEARD = java.util.Set.of("villager_smith", "villager_innkeeper", "villager_elder", "villager_fishmonger");
    static final java.util.Set<String> LONG_HAIR = java.util.Set.of("villager_baker", "villager_tailor", "villager_priestess", "villager_girl");

    /** The people of Rodorio: Greek tunics and work clothes (DESIGN: "Rodório com vida"). */
    static void writeVillagers() throws IOException {
        // name, skin, hair, tunic, sleeves, pants, boots, accent
        humanoid("villager_smith", 0xB07A52, 0x1E1A18, 0x5A3A22, 0xB07A52, 0x3A2E26, 0x2A1E14, 0x8A8A90, false);      // leather apron, bare arms
        humanoid("villager_baker", 0xF0C8A8, 0x8A3A1E, 0xF2EEE6, 0xF2EEE6, 0xC8B89A, 0x6A4A2A, 0xE8C060, false);      // white with flour
        humanoid("villager_fishmonger", 0xC89070, 0x3A2A1A, 0x2E5A7A, 0x2E5A7A, 0x6A5A40, 0x3A2A1A, 0xD8D0B0, false);
        humanoid("villager_tailor", 0xF4D2B8, 0x15151C, 0x3A6AC8, 0x3A6AC8, 0x2A3A6A, 0x6A4A2A, 0xFFD54A, false);      // blue dress, gold brooch
        humanoid("villager_innkeeper", 0xD8A07A, 0x7A7A7A, 0x8A2E22, 0x8A2E22, 0x4A3A2A, 0x2A1E14, 0xC8A050, false);
        humanoid("villager_elder", 0xE0B494, 0xE8E8E8, 0xD8CCB0, 0xD8CCB0, 0xC8BC9E, 0x6A4A2A, 0x8A6A3A, false);      // long beige robe
        humanoid("villager_priestess", 0xF6DCC6, 0x6A4026, 0xF8F6F0, 0xF8F6F0, 0xF0ECE0, 0xC8A050, 0xFFD54A, false); // white robe of Athena
        humanoid("villager_boy", 0xE8B890, 0x5A3418, 0x5AA040, 0xE8B890, 0x6A4A2A, 0x5A3A22, 0xE8E0C0, false);
        humanoid("villager_girl", 0xF0CCAE, 0xE0B050, 0xE06A8A, 0xE06A8A, 0xE06A8A, 0x8A5A3A, 0xFFFFFF, false);
        // the people of the Sanctuary hub
        humanoid("villager_hub_oracle", 0xF2D6C0, 0xEDE6D6, 0xF8F4EA, 0xF8F4EA, 0xF0E8D8, 0xC8A050, 0xFFB030, true);   // hooded white robe, gold
        humanoid("villager_hub_herald", 0xD8A884, 0x3A2A1A, 0x2A4A9A, 0x2A4A9A, 0xE8E0D0, 0x4A3A2A, 0xFFD54A, false);  // blue tabard
        humanoid("villager_hub_forgemaster", 0xA8704A, 0x2A2A2A, 0x3A2E26, 0xA8704A, 0x2A2420, 0x1A1410, 0xFF7A2A, false); // soot and embers
        humanoid("villager_hub_gatekeeper", 0xC89474, 0x101014, 0x2A2236, 0x2A2236, 0x1E1A26, 0x14101A, 0xB070FF, false); // dark with violet
        humanoid("villager_hub_merchant", 0xF0C8A8, 0x7A3A1E, 0x3A8A4A, 0x3A8A4A, 0xC8B080, 0x6A4A2A, 0xFFD54A, false);
        humanoid("villager_hub_broker", 0xE0B494, 0x8A8A8A, 0x6A2A4A, 0xE8E0D0, 0x3A2A30, 0x2A1E14, 0xFFD54A, false);
        humanoid("villager_hub_trainer", 0xB8804E, 0x1A1410, 0xC0C0C8, 0xB8804E, 0x7A5A3A, 0x3A2A1A, 0xE04A4A, false);
        humanoid("villager_hub_arena_master", 0xC08A64, 0x5A3A1A, 0x9A2A2A, 0x9A2A2A, 0xC8A050, 0x4A2A14, 0xFFD54A, false);
    }

    // ------------------------------------------------------------------ Saint skins (64x64), faithful to the anime

    /** Hair styles of the Saints. */
    enum Hair { SHORT, SPIKY, CURLY, LONG, VERY_LONG, WILD_LONG }

    /** Marks on the face: 0 none, 1 = the two dots of Mu, 2 = bindi of Shaka, 3 = grin with teeth, 4 = stern brow. */
    static void saintSkin(String name, int skin, int hair, int eyes, Hair style, boolean closedEyes, int mark, int suit) throws IOException {
        BufferedImage s = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        int hairDark = shade(hair, 0.72), hairLight = shade(hair, 1.18), skinShade = shade(skin, 0.82);
        boolean longHair = style == Hair.LONG || style == Hair.VERY_LONG || style == Hair.WILD_LONG;
        // ---- head base: skin everywhere, hair on top and back
        box(s, 0, 0, 8, 8, 8, skin);
        fill(s, 8, 0, 16, 8, hair);                 // top
        fill(s, 24, 8, 32, 16, hair);               // back
        for (int x = 24; x < 32; x += 2) {
            fill(s, x, 9, x + 1, 16, hairDark);     // strands on the back
        }
        // sides: long hair covers the whole side, short hair only the top rows with a sideburn
        int sideRows = longHair ? 8 : style == Hair.CURLY ? 5 : 3;
        fill(s, 0, 8, 8, 8 + sideRows, hair);
        fill(s, 16, 8, 24, 8 + sideRows, hair);
        if (!longHair) {
            fill(s, 6, 8, 8, 13, hair);             // sideburns near the face
            fill(s, 16, 8, 18, 13, hair);
            fill(s, 1, 12, 3, 13, skinShade);       // ear
            fill(s, 21, 12, 23, 13, skinShade);
        }
        // ---- face (front 8..16 x 8..16)
        switch (style) {
            case LONG, VERY_LONG -> {                // center-parted fringe framing the face
                fill(s, 8, 8, 16, 9, hair);
                fill(s, 8, 9, 10, 12, hair);
                fill(s, 14, 9, 16, 12, hair);
                set(s, 11, 8, hairDark);
                set(s, 12, 8, hairDark);
            }
            case WILD_LONG -> {                      // messy bangs over the brow
                fill(s, 8, 8, 16, 10, hair);
                set(s, 9, 10, hair);
                set(s, 12, 10, hair);
                set(s, 14, 10, hair);
                fill(s, 8, 10, 9, 14, hair);
                fill(s, 15, 10, 16, 14, hair);
            }
            case SPIKY -> {                          // hair pulled up, forehead shows
                fill(s, 8, 8, 16, 9, hair);
                set(s, 8, 9, hair);
                set(s, 15, 9, hair);
            }
            case CURLY -> {
                fill(s, 8, 8, 16, 10, hair);
                set(s, 9, 9, hairLight);
                set(s, 12, 9, hairLight);
                set(s, 14, 9, hairLight);
                set(s, 10, 10, hair);
                set(s, 13, 10, hair);
            }
            default -> fill(s, 8, 8, 16, 10, hair);
        }
        // brows (Mu has none, only his two dots)
        int brow = mark == 4 ? shade(hairDark, 0.8) : hairDark;
        if (mark != 1) {
            fill(s, 9, 10, 11, 11, brow);
            fill(s, 13, 10, 15, 11, brow);
        }
        if (mark == 1) {
            set(s, 10, 10, 0xB03A7A);
            set(s, 13, 10, 0xB03A7A);
        }
        if (mark == 2) {
            set(s, 11, 10, 0xD02030);
            set(s, 12, 10, 0xD02030);
        }
        if (mark == 6) {                             // beauty mark under the left eye (Aphrodite)
            set(s, 14, 13, 0x5A2A3A);
        }
        if (mark == 7) {                             // scar across the lost left eye (Isaak of the Kraken)
            fill(s, 13, 9, 14, 14, 0x8A3A34);
            set(s, 14, 10, 0x8A3A34);
            set(s, 12, 13, 0x8A3A34);
        }
        if (mark == 5) {                             // red headband (Aiolos)
            fill(s, 0, 9, 32, 10, 0xC02828);
        }
        // eyes
        if (closedEyes) {
            fill(s, 9, 12, 11, 13, shade(skin, 0.55));
            fill(s, 13, 12, 15, 13, shade(skin, 0.55));
        } else {
            set(s, 9, 11, 0xF4F4F4);
            set(s, 10, 11, eyes);
            set(s, 13, 11, eyes);
            set(s, 14, 11, 0xF4F4F4);
            set(s, 10, 12, shade(eyes, 0.6));
            set(s, 13, 12, shade(eyes, 0.6));
            set(s, 9, 12, skinShade);
            set(s, 14, 12, skinShade);
        }
        // nose and mouth
        set(s, 11, 13, skinShade);
        set(s, 12, 13, skinShade);
        if (mark == 3) {
            fill(s, 10, 14, 14, 15, 0x5A1A1A);
            set(s, 11, 14, 0xF0F0F0);
            set(s, 12, 14, 0xF0F0F0);
        } else {
            fill(s, 11, 14, 13, 15, shade(skin, 0.62));
        }
        // ---- hat layer (32,0): volume of the hair
        fill(s, 40, 0, 48, 8, hairLight);           // top
        fill(s, 56, 8, 64, 16, hair);               // back
        switch (style) {
            case SPIKY -> {
                for (int x = 40; x < 48; x++) {
                    set(s, x, (x % 2 == 0) ? 0 : 1, hairLight);
                }
                for (int x = 32; x < 40; x++) {      // spikes on the sides
                    if (x % 2 == 0) {
                        fill(s, x, 8, x + 1, 10, hair);
                    }
                }
                for (int x = 48; x < 56; x++) {
                    if (x % 2 == 1) {
                        fill(s, x, 8, x + 1, 10, hair);
                    }
                }
                for (int x = 40; x < 48; x += 2) {   // spikes over the forehead
                    set(s, x, 8, hairLight);
                }
            }
            case CURLY -> {
                for (int x = 32; x < 64; x++) {
                    for (int y = 8; y < 12; y++) {
                        if ((x + y) % 3 != 0 && !(x >= 40 && x < 48 && y > 8)) {
                            set(s, x, y, (x + y) % 2 == 0 ? hair : hairLight);
                        }
                    }
                }
            }
            default -> {
                if (longHair) {
                    fill(s, 32, 8, 40, 16, hair);    // hair falls over the sides
                    fill(s, 48, 8, 56, 16, hair);
                    for (int y = 8; y < 16; y += 2) {
                        set(s, 33, y, hairDark);
                        set(s, 54, y, hairDark);
                    }
                    if (style == Hair.WILD_LONG) {
                        for (int x = 32; x < 64; x += 3) {
                            set(s, x, 8, hairLight);
                        }
                    }
                } else {
                    fill(s, 32, 8, 40, 10, hair);
                    fill(s, 48, 8, 56, 10, hair);
                }
            }
        }
        // ---- body: dark undersuit (the Gold cloth goes on top), hands with skin
        box(s, 16, 16, 8, 12, 4, suit);
        box(s, 40, 16, 4, 12, 4, suit);
        fill(s, 40, 28, 56, 32, skin);
        box(s, 32, 48, 4, 12, 4, suit);
        fill(s, 32, 60, 48, 64, skin);
        box(s, 0, 16, 4, 12, 4, shade(suit, 0.85));
        box(s, 16, 48, 4, 12, 4, shade(suit, 0.85));
        fill(s, 20, 20, 28, 21, skin);              // neck line
        // long hair down the back: jacket layer, back face (32..40 x 36..48)
        if (longHair) {
            int rows = style == Hair.VERY_LONG ? 12 : style == Hair.WILD_LONG ? 10 : 7;
            fill(s, 32, 36, 40, 36 + rows, hair);
            for (int x = 32; x < 40; x += 2) {
                fill(s, x, 36, x + 1, 36 + rows, hairDark);
            }
            if (style == Hair.WILD_LONG) {
                for (int x = 32; x < 40; x += 2) {
                    set(s, x, 36 + rows, hair);
                }
            }
            // and over the shoulders on the sides of the body
            fill(s, 16, 36, 20, 36 + Math.min(rows, 6), hair);
            fill(s, 28, 36, 32, 36 + Math.min(rows, 6), hair);
        }
        ImageIO.write(s, "png", file(ASSETS.resolve("textures/entity/saint_" + name + ".png")));
    }

    static void writeSaintSkins() throws IOException {
        int suit = 0x2A2C3E;
        // Mu of Aries: fair skin, long lavender hair, green eyes, the two dots instead of brows
        saintSkin("aries", 0xF3D6BE, 0xB9A2DC, 0x3F8A6A, Hair.LONG, false, 1, suit);
        // Aldebaran of Taurus: tanned skin, short dark brown hair, dark eyes (horned helmet on top)
        saintSkin("taurus", 0xB07A52, 0x3E2616, 0x2A1A10, Hair.SHORT, false, 4, 0x2E2A2A);
        // Saga of Gemini: long blue hair, blue eyes; the dark Saga: wild grey-white hair, red eyes
        saintSkin("gemini", 0xEDC9AA, 0x3D5BAE, 0x2F57A8, Hair.LONG, false, 0, suit);
        saintSkin("gemini_dark", 0xDDBDA2, 0xCFCFD8, 0xD42020, Hair.WILD_LONG, false, 4, 0x1E1626);
        // Death Mask of Cancer: short spiky dark blue hair, red eyes, cruel grin
        saintSkin("cancer", 0xE2BC9A, 0x2E3C78, 0xA01818, Hair.SPIKY, false, 3, 0x1E2030);
        // Aiolia of Leo: curly brown hair, green eyes
        saintSkin("leo", 0xE6B892, 0x8A5A2C, 0x2F8A52, Hair.CURLY, false, 0, suit);
        // Shaka of Virgo: very long blond hair, eyes always closed, red bindi
        saintSkin("virgo", 0xF4D6B8, 0xF2D46C, 0x3A6AD0, Hair.VERY_LONG, true, 2, 0x3A2E40);
        // Dohko of Libra (young): spiky brown hair, green eyes
        saintSkin("libra", 0xE4B48C, 0x5A3418, 0x3A7A44, Hair.SPIKY, false, 0, suit);
        // Milo of Scorpio: long voluminous wavy indigo hair, blue eyes
        saintSkin("scorpio", 0xEEC6A2, 0x34307E, 0x3A6AB8, Hair.WILD_LONG, false, 0, 0x2A1E30);
        // Aiolos of Sagittarius: short brown hair with the red headband, blue-green eyes
        // Shura of Capricorn: tanned, short black-green hair, stern
        saintSkin("capricorn", 0xD6A078, 0x1E2A22, 0x2A2A2A, Hair.SHORT, false, 4, 0x26262E);
        // Camus of Aquarius: pale, long dark teal hair, blue eyes
        saintSkin("aquarius", 0xF0D4C0, 0x2C5868, 0x3A78B8, Hair.LONG, false, 0, 0x22303E);
        // Aphrodite of Pisces: very pale, long light blue wavy hair, blue eyes, a beauty mark
        saintSkin("pisces", 0xF8E0D2, 0x8CCCE6, 0x3A8AD0, Hair.WILD_LONG, false, 6, 0x2E2A3E);
        // Misty of the Lizard (Silver): pale, long golden blond hair, blue eyes
        saintSkin("misty", 0xF6DCC8, 0xF0D474, 0x3A80D0, Hair.LONG, false, 0, 0x2E3440);
        saintSkin("sagittarius", 0xE6B892, 0x7A4A24, 0x3A8A8A, Hair.SHORT, false, 5, suit);
        // Isaak, Marina General of the Kraken: green hair, green eyes, the left eye lost under a scar
        saintSkin("isaak", 0xF2D6C2, 0x2E8A4E, 0x2E9A5A, Hair.WILD_LONG, false, 7, 0x1E2A3A);
    }

    /** The five Bronze Saints of the Galactic War (tournament fighters and the travel screen scenes). */
    static void writeBronzeSkins() throws IOException {
        int suit = 0x2A2C3E;
        // Seiya of Pegasus: spiky brown hair, brown eyes
        saintSkin("pegasus", 0xEEC29E, 0x5A3418, 0x5A3A22, Hair.SPIKY, false, 0, suit);
        // Shiryu of the Dragon: very long straight black hair, dark green eyes
        saintSkin("dragon", 0xEEC6A4, 0x15151C, 0x2E5A3E, Hair.VERY_LONG, false, 4, 0x1E2A22);
        // Hyoga of the Swan: blond hair, blue eyes
        saintSkin("cygnus", 0xF6DCC6, 0xF0D27A, 0x3A78C8, Hair.SHORT, false, 0, 0x2A3040);
        // Shun of Andromeda: soft green hair down to the neck, green eyes
        saintSkin("andromeda", 0xF8DCC8, 0x3E8A4A, 0x3A8A52, Hair.LONG, false, 0, 0x3A2A36);
        // Ikki of the Phoenix: wild spiky dark blue hair, stern blue eyes
        saintSkin("phoenix", 0xDDAE88, 0x1E2440, 0x2A4A8A, Hair.SPIKY, false, 4, 0x2A1E1E);
    }

    static void writeEnemies() throws IOException {
        // renegade soldier: worn Sanctuary armor, torn dark red cape colors
        humanoid("renegade_soldier", 0xC9946A, 0x4A3020, 0x6B4A2B, 0x5A3E22, 0x4A3A2A, 0x2A1E14, 0x9E1F1F, false);
        // apprentice hunter: green hood, leather
        humanoid("apprentice_hunter", 0xD9A47A, 0x3E5A2A, 0x4A6B2B, 0x3E5A2A, 0x5A4A30, 0x3A2A1A, 0xE8C060, true);
        // black knight: pale skin, black hair (the cloth covers the rest)
        // the host of the Galactic Tournament: bald, black suit (a butler of the Kido Foundation)
        humanoid("tournament_host", 0xE0B494, 0xD8AC8C, 0x1A1A22, 0x1A1A22, 0x1A1A22, 0x0E0E12, 0xE8E8EC, false);
        humanoid("black_knight", 0xB8A8B8, 0x15101F, 0x1E1828, 0x1E1828, 0x15101F, 0x0E0A14, 0x7A3CFF, false);

        // items
        BufferedImage star = img16();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                double dx = (x - 7.5) / 7.5, dy = (y - 7.5) / 7.5;
                double v = Math.max(Math.exp(-Math.abs(dy) * 9) * (1 - Math.abs(dx)), Math.exp(-Math.abs(dx) * 9) * (1 - Math.abs(dy)));
                v = Math.max(v, Math.exp(-(dx * dx + dy * dy) * 6));
                if (v > 0.25) {
                    set(star, x, y, shade(0xFFD54A, 0.6 + v * 0.6));
                }
            }
        }
        set(star, 7, 7, 0xFFFFFF);
        set(star, 8, 8, 0xFFFFFF);
        save(star, "item/star_fragment");

        BufferedImage shadow = img16();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                double dx = (x - 7.5) / 3.5, dy = (y - 7.5) / 7.0;
                if (Math.abs(dx) + Math.abs(dy) <= 1.0) {
                    int c = Math.abs(dx) + Math.abs(dy) > 0.8 ? 0x1A0A30 : shade(0x7A3CFF, 0.6 + (15 - y) / 30.0);
                    set(shadow, x, y, c);
                }
            }
        }
        set(shadow, 7, 4, 0xD8B8FF);
        save(shadow, "item/shadow_fragment");

        BufferedImage herb = img16();
        int[][] leaves = {{7, 2, 9, 7}, {3, 5, 7, 9}, {9, 5, 13, 9}, {5, 9, 8, 12}, {8, 9, 11, 12}};
        for (int[] l : leaves) {
            for (int x = l[0]; x <= l[2]; x++) {
                for (int y = l[1]; y <= l[3]; y++) {
                    set(herb, x, y, shade(0x3FBF5A, 0.75 + (x + y) % 3 * 0.12));
                }
            }
        }
        for (int y = 9; y <= 14; y++) {
            set(herb, 8, y, 0x2E7A38);
        }
        set(herb, 8, 5, 0xFFF6A0);
        save(herb, "item/healing_herb");

        // key of the Death Queen Island: dark bronze key with a red gem
        BufferedImage key = img16();
        for (int x = 3; x <= 7; x++) {
            for (int y = 2; y <= 6; y++) {
                boolean ring = (x == 3 || x == 7 || y == 2 || y == 6);
                if (ring) {
                    set(key, x, y, 0xB8862E);
                }
            }
        }
        set(key, 5, 4, 0xD02A2A);
        for (int i = 0; i < 8; i++) {
            set(key, 7 + i, 7 + i, 0xC9973A);
            set(key, 6 + i, 7 + i, 0x7A5418);
        }
        set(key, 11, 13, 0xC9973A);
        set(key, 12, 12, 0xC9973A);
        set(key, 13, 10, 0xC9973A);
        save(key, "item/death_queen_key");

        // treasure key of the island: golden key with a purple gem
        BufferedImage tkey = img16();
        for (int x = 2; x <= 7; x++) {
            for (int y = 2; y <= 7; y++) {
                if (x == 2 || x == 7 || y == 2 || y == 7) {
                    set(tkey, x, y, 0xFFD54A);
                }
            }
        }
        set(tkey, 4, 4, 0xA24CFF);
        set(tkey, 5, 5, 0xC98CFF);
        set(tkey, 4, 5, 0x7A3CFF);
        set(tkey, 5, 4, 0x7A3CFF);
        for (int i = 0; i < 7; i++) {
            set(tkey, 8 + i, 8 + i, 0xFFE07A);
            set(tkey, 7 + i, 8 + i, 0xB8862E);
        }
        set(tkey, 12, 14, 0xFFE07A);
        set(tkey, 13, 11, 0xFFE07A);
        set(tkey, 10, 13, 0xFFE07A);
        save(tkey, "item/treasure_key");

        // Island Core: a black rock orb with glowing purple and lava cracks
        BufferedImage core = img16();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                double dx = (x - 7.5) / 6.0, dy = (y - 7.5) / 6.0;
                double d = dx * dx + dy * dy;
                if (d <= 1) {
                    boolean crack = (x * 3 + y * 5) % 7 == 0 || (x == y && d < 0.6);
                    int c = crack ? (y < 8 ? 0xC98CFF : 0xFF7A2A) : shade(0x2A2433, 1.2 - d * 0.6);
                    set(core, x, y, d > 0.85 ? 0x120E18 : c);
                }
            }
        }
        set(core, 6, 5, 0xF0E0FF);
        set(core, 7, 6, 0xE0C8FF);
        save(core, "item/dungeon_core");

        // experience potions: a round bottle with a cork, one liquid colour per tier
        String[] potionNames = {"minor", "common", "greater", "supreme"};
        int[] potionColors = {0x6BE36B, 0x4FB8FF, 0xB46BFF, 0xFFD54A};
        for (int t = 0; t < 4; t++) {
            BufferedImage potion = img16();
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    double dx = (x - 7.5) / 5.0, dy = (y - 10.5) / 4.8;
                    double d = dx * dx + dy * dy;
                    if (d <= 1) {
                        int c = d > 0.78 ? 0x2A3440 : y < 8 ? 0xBFD8E8 : shade(potionColors[t], 1.25 - d * 0.5 - (y - 8) * 0.04);
                        set(potion, x, y, c);
                    }
                }
            }
            for (int y = 2; y <= 5; y++) {
                set(potion, 6, y, 0x2A3440);
                set(potion, 9, y, 0x2A3440);
                set(potion, 7, y, 0xBFD8E8);
                set(potion, 8, y, 0xBFD8E8);
            }
            for (int x = 6; x <= 9; x++) {
                set(potion, x, 1, 0x8A5A30);
                set(potion, x, 2, 0xA8743E);
            }
            set(potion, 5, 9, 0xFFFFFF);
            set(potion, 5, 10, 0xE8F4FF);
            if (t == 3) {
                set(potion, 9, 11, 0xFFFFFF);
                set(potion, 7, 13, 0xFFF6C0);
            }
            save(potion, "item/xp_potion_" + potionNames[t]);
        }

        // Celestial Feather: a long white feather with a golden shaft and a light-blue glow at the tip
        BufferedImage feather = img16();
        for (int i = 0; i < 13; i++) {
            int x = 2 + i, y = 13 - i;
            set(feather, x, y, i < 3 ? 0xC9973A : 0xFFE08A);
            if (i >= 2) {
                int w = i < 10 ? 2 : 1;
                for (int k = 1; k <= w; k++) {
                    set(feather, x - k, y - k + 1, i > 10 ? 0xCFF4FF : 0xFFFFFF);
                    set(feather, x + k - 1, y + k, i > 10 ? 0xAEE6FF : 0xE8F0FA);
                }
            }
        }
        set(feather, 14, 1, 0x9FE0FF);
        set(feather, 13, 1, 0xCFF4FF);
        save(feather, "item/celestial_feather");

        // Silver Ruins key: polished silver with a pale blue gem
        BufferedImage skey = img16();
        for (int x = 2; x <= 7; x++) {
            for (int y = 2; y <= 7; y++) {
                if (x == 2 || x == 7 || y == 2 || y == 7) {
                    set(skey, x, y, (x + y) % 3 == 0 ? 0xFFFFFF : 0xC8D0DC);
                }
            }
        }
        set(skey, 4, 4, 0x9FD8FF);
        set(skey, 5, 5, 0xCFF4FF);
        set(skey, 4, 5, 0x5FA8E0);
        set(skey, 5, 4, 0x5FA8E0);
        for (int i = 0; i < 7; i++) {
            set(skey, 8 + i, 8 + i, 0xE6EAF0);
            set(skey, 7 + i, 8 + i, 0x8A94A4);
        }
        set(skey, 12, 14, 0xE6EAF0);
        set(skey, 13, 11, 0xE6EAF0);
        set(skey, 10, 13, 0xE6EAF0);
        save(skey, "item/silver_ruins_key");

        // Silver Core: a silver orb with pale blue light
        BufferedImage score = img16();
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                double dx = (x - 7.5) / 6.0, dy = (y - 7.5) / 6.0, d = dx * dx + dy * dy;
                if (d <= 1) {
                    boolean crack = (x * 5 + y * 3) % 7 == 0;
                    set(score, x, y, d > 0.85 ? 0x50586A : crack ? 0x9FD8FF : shade(0xC8D0DC, 1.25 - d * 0.6));
                }
            }
        }
        set(score, 6, 5, 0xFFFFFF);
        save(score, "item/silver_core");

        // Key of the 12 Houses: a gold key with a red sun on the bow
        BufferedImage hkey = img16();
        for (int x = 1; x <= 7; x++) {
            for (int y = 1; y <= 7; y++) {
                double dx = (x - 4) / 3.0, dy = (y - 4) / 3.0;
                if (dx * dx + dy * dy <= 1.05) {
                    set(hkey, x, y, dx * dx + dy * dy < 0.35 ? 0xE03A2A : 0xFFD54A);
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            set(hkey, 7 + i, 7 + i, 0xFFE07A);
            set(hkey, 6 + i, 7 + i, 0xB8862E);
        }
        set(hkey, 12, 14, 0xFFE07A);
        set(hkey, 13, 11, 0xFFE07A);
        set(hkey, 10, 13, 0xFFE07A);
        save(hkey, "item/twelve_houses_key");

        // Cosmo essence: golden flask with glowing content
        BufferedImage essence = img16();
        for (int x = 4; x <= 11; x++) {
            for (int y = 6; y <= 14; y++) {
                double dx = (x - 7.5) / 4, dy = (y - 10.5) / 4.5;
                if (dx * dx + dy * dy <= 1) {
                    set(essence, x, y, y < 9 ? 0xFFF6C0 : shade(0xFFD54A, 1.1 - (y - 9) * 0.06));
                }
            }
        }
        for (int y = 2; y <= 5; y++) {
            set(essence, 7, y, 0xC0C8D0);
            set(essence, 8, y, 0xE0E8F0);
        }
        set(essence, 6, 10, 0xFFFFFF);
        save(essence, "item/cosmo_essence");

        // Cosmo items: golden base (layer0) + grayscale gem tinted with the rarity color (layer1)
        BufferedImage amulet = img16(), amuletGem = img16();
        for (int i = 0; i < 7; i++) {
            set(amulet, 3 + i, 2 + (i < 4 ? i : 6 - i) / 2, 0xC9973A);
            set(amulet, 12 - i, 2 + (i < 4 ? i : 6 - i) / 2, 0xC9973A);
        }
        for (int x = 5; x <= 10; x++) {
            for (int y = 7; y <= 13; y++) {
                double dx = (x - 7.5) / 3, dy = (y - 10) / 3.5;
                if (Math.abs(dx) + Math.abs(dy) <= 1) {
                    set(amulet, x, y, 0xE8C766);
                    if (Math.abs(dx) + Math.abs(dy) <= 0.6) {
                        set(amuletGem, x, y, gray(170 + (13 - y) * 12));
                    }
                }
            }
        }
        set(amuletGem, 7, 9, 0xFFFFFF);
        save(amulet, "item/cosmo_amulet");
        save(amuletGem, "item/cosmo_amulet_gem");

        BufferedImage bracelet = img16(), braceletGem = img16();
        for (int x = 2; x <= 13; x++) {
            for (int y = 5; y <= 10; y++) {
                boolean edge = y == 5 || y == 10;
                set(bracelet, x, y, edge ? 0x8C6A1E : shade(0xE8C766, 0.85 + (x % 3) * 0.08));
            }
        }
        for (int x = 6; x <= 9; x++) {
            for (int y = 6; y <= 9; y++) {
                set(braceletGem, x, y, gray(200 + (x - y) * 10));
            }
        }
        save(bracelet, "item/cosmo_bracelet");
        save(braceletGem, "item/cosmo_bracelet_gem");

        BufferedImage relic = img16(), relicGem = img16();
        for (int y = 3; y <= 14; y++) {
            int half = y < 6 ? (y - 2) : y > 11 ? 14 - y + 1 : 4;
            for (int x = 8 - half; x <= 7 + half; x++) {
                set(relic, x, y, x == 8 - half || x == 7 + half ? 0x8C6A1E : 0xD8C9A0);
            }
        }
        for (int y = 6; y <= 11; y++) {
            set(relicGem, 7, y, gray(230));
            set(relicGem, 8, y, gray(200));
        }
        for (int x = 5; x <= 10; x++) {
            set(relicGem, x, 8, gray(215));
        }
        save(relic, "item/cosmo_relic");
        save(relicGem, "item/cosmo_relic_gem");
    }

    /** Athena statue: white marble with a golden helmet. */
    static void writeStatueSkin() throws IOException {
        BufferedImage s = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(7);
        for (int x = 0; x < 64; x++) {
            for (int y = 0; y < 64; y++) {
                int g = 222 + random.nextInt(22);
                if (random.nextInt(40) == 0) {
                    g -= 40; // marble veins
                }
                set(s, x, y, (g << 16) | (g << 8) | Math.min(255, g + 6));
            }
        }
        int gold = 0xE8C766;
        fill(s, 0, 0, 32, 9, gold);              // helmet
        fill(s, 43, 0, 45, 8, gold);             // crest
        fill(s, 9, 11, 11, 12, 0xB8B8C0);        // carved eyes
        fill(s, 13, 11, 15, 12, 0xB8B8C0);
        fill(s, 20, 28, 28, 30, gold);           // belt
        fill(s, 44, 29, 48, 32, gold);           // hand holding the staff
        ImageIO.write(s, "png", file(ASSETS.resolve("textures/entity/athena_statue.png")));
    }

    // ------------------------------------------------------------------ helpers

    static void box(BufferedImage img, int u, int v, int w, int h, int d, int color) {
        fill(img, u + d, v, u + d + w * 2, v + d, shade(color, 1.1));
        fill(img, u, v + d, u + 2 * (w + d), v + d + h, color);
    }

    static void fill(BufferedImage img, int x0, int y0, int x1, int y1, int color) {
        for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
                set(img, x, y, color);
            }
        }
    }

    static void rect(BufferedImage img, int x0, int y0, int x1, int y1, int g) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                boolean edge = x == x0 || y == y0 || x == x1 || y == y1;
                set(img, x, y, gray(edge ? g - 80 : g));
            }
        }
    }

    static BufferedImage img16() {
        return new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
    }

    static int gray(int g) {
        g = Math.max(0, Math.min(255, g));
        return (g << 16) | (g << 8) | g;
    }

    static int shade(int color, double f) {
        int r = (int) Math.min(255, ((color >> 16) & 0xFF) * f);
        int g = (int) Math.min(255, ((color >> 8) & 0xFF) * f);
        int b = (int) Math.min(255, (color & 0xFF) * f);
        return (r << 16) | (g << 8) | b;
    }

    static void set(BufferedImage img, int x, int y, int rgb) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
            img.setRGB(x, y, 0xFF000000 | rgb);
        }
    }

    static void save(BufferedImage img, String name) throws IOException {
        ImageIO.write(img, "png", file(ASSETS.resolve("textures/" + name + ".png")));
    }

    static File file(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        return path.toFile();
    }

    static void write(Path path, String text) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, text, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ particles (32x32 white sprites, tinted in game)

    interface Shape {
        /** @return intensity 0..1 at normalized coordinates (-1..1, y down). */
        double at(double x, double y);
    }

    static void particle(String name, Shape shape) throws IOException {
        int size = 32;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int px = 0; px < size; px++) {
            for (int py = 0; py < size; py++) {
                // 2x2 supersampling for smooth edges
                double sum = 0;
                for (int sx = 0; sx < 2; sx++) {
                    for (int sy = 0; sy < 2; sy++) {
                        double x = ((px + 0.25 + sx * 0.5) / size) * 2 - 1;
                        double y = ((py + 0.25 + sy * 0.5) / size) * 2 - 1;
                        sum += Math.max(0, Math.min(1, shape.at(x, y)));
                    }
                }
                int a = (int) Math.round(sum / 4 * 255);
                img.setRGB(px, py, (a << 24) | 0xFFFFFF);
            }
        }
        ImageIO.write(img, "png", file(ASSETS.resolve("textures/particle/" + name + ".png")));
        write(ASSETS.resolve("particles/" + name + ".json"), "{\"textures\": [\"cosmocraft:" + name + "\"]}\n");
    }

    static double smooth(double edge0, double edge1, double v) {
        double t = Math.max(0, Math.min(1, (v - edge0) / (edge1 - edge0)));
        return t * t * (3 - 2 * t);
    }

    static void writeParticles() throws IOException {
        particle("glow", (x, y) -> {
            double r = Math.sqrt(x * x + y * y);
            return Math.exp(-r * r * 4.5) * (1 - smooth(0.85, 1.0, r));
        });
        particle("spark", (x, y) -> {
            double ax = Math.abs(x), ay = Math.abs(y);
            double cross = Math.max(Math.exp(-ay * 22) * (1 - ax), Math.exp(-ax * 22) * (1 - ay));
            double r = Math.sqrt(x * x + y * y);
            return cross + Math.exp(-r * r * 18) * 0.9;
        });
        particle("feather", (x, y) -> {
            // a leaf-like feather along the diagonal with a bright quill
            double u = (x + y) / Math.sqrt(2), v = (x - y) / Math.sqrt(2);
            double half = 0.32 * Math.sqrt(Math.max(0, 1 - u * u));
            double body = 1 - smooth(half * 0.7, half, Math.abs(v));
            double quill = Math.exp(-v * v * 600) * (Math.abs(u) < 0.95 ? 1 : 0);
            return body * 0.7 + quill;
        });
        particle("crystal", (x, y) -> {
            // elongated hexagonal shard
            double ax = Math.abs(x) / 0.45, ay = Math.abs(y);
            double d = Math.max(ax, ay * 0.6 + ax * 0.5);
            double fill = 1 - smooth(0.8, 0.92, d);
            double facet = Math.abs(x) < 0.04 ? 0.3 : 0;
            return fill * (0.55 + 0.45 * (1 - ay)) + facet;
        });
        particle("link", (x, y) -> {
            // chain link: oval ring
            double r = Math.sqrt((x / 0.55) * (x / 0.55) + (y / 0.9) * (y / 0.9));
            return Math.exp(-Math.pow((r - 0.75) * 7, 2));
        });
        particle("flame", (x, y) -> {
            // teardrop pointing up
            double yy = (y + 1) / 2; // 0 top, 1 bottom
            double width = 0.75 * Math.pow(yy, 0.8) * (1 - smooth(0.75, 1.0, yy) * 0.6);
            double body = 1 - smooth(width * 0.5, width, Math.abs(x));
            return body * (0.4 + 0.6 * yy) * (1 - smooth(0.9, 1.0, yy));
        });
        particle("star", (x, y) -> {
            double angle = Math.atan2(y, x) + Math.PI / 2;
            double r = Math.sqrt(x * x + y * y);
            double k = Math.cos(5 * angle);
            double edge = 0.42 + 0.42 * Math.pow((k + 1) / 2, 2.5);
            return (1 - smooth(edge * 0.85, edge, r)) * (0.6 + 0.4 * (1 - r)) + Math.exp(-r * r * 20) * 0.5;
        });
        particle("ring", (x, y) -> {
            double r = Math.sqrt(x * x + y * y);
            return Math.exp(-Math.pow((r - 0.78) * 9, 2));
        });
    }

    // ------------------------------------------------------------------ effect textures (rendered geometry, 128x128)

    static void effect(String name, int size, Shape shape) throws IOException {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int px = 0; px < size; px++) {
            for (int py = 0; py < size; py++) {
                double x = ((px + 0.5) / size) * 2 - 1;
                double y = ((py + 0.5) / size) * 2 - 1;
                double v = Math.max(0, Math.min(1, shape.at(x, y)));
                int a = (int) Math.round(v * 255);
                img.setRGB(px, py, (a << 24) | 0xFFFFFF);
            }
        }
        ImageIO.write(img, "png", file(ASSETS.resolve("textures/effect/" + name + ".png")));
    }

    static void writeEffects() throws IOException {
        effect("glow", 128, (x, y) -> {
            double r = Math.sqrt(x * x + y * y);
            return Math.exp(-r * r * 5) * (1 - smooth(0.8, 1.0, r)) + Math.exp(-r * r * 60) * 0.6;
        });
        effect("flare", 128, (x, y) -> {
            double r = Math.sqrt(x * x + y * y);
            double a = Math.atan2(y, x);
            double rays = Math.pow(Math.abs(Math.cos(a * 4)), 40) * 0.9 + Math.pow(Math.abs(Math.cos(a * 4 + Math.PI / 4)), 60) * 0.5;
            double core = Math.exp(-r * r * 30);
            double halo = Math.exp(-r * r * 4) * 0.35;
            return (core + halo + rays * Math.exp(-r * 2.2)) * (1 - smooth(0.85, 1.0, r));
        });
        effect("streak", 64, (x, y) -> {
            // soft horizontal band, brighter at the center line
            return Math.exp(-y * y * 18) * (1 - Math.abs(x) * 0.2);
        });
    }

    /** Glowmask for an armor: accent parts glow fully, trims glow along their edges. */
    static void writeGlowmask(Palette p, int[][] uv) throws IOException {
        BufferedImage img = new BufferedImage(TEX, TEX, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < CUBES.size(); i++) {
            Cube c = CUBES.get(i);
            int u = uv[i][0], v = uv[i][1];
            if (c.part().equals("accent")) {
                for (int x = 0; x < c.uvW(); x++) {
                    for (int y = 0; y < c.uvH(); y++) {
                        set(img, u + x, v + y, shade(p.accent(), 1.2));
                    }
                }
            } else if (c.part().equals("trim")) {
                // the front face border lines
                int fx = u + c.sz(), fy = v + c.sz();
                for (int x = 0; x < c.sx(); x++) {
                    set(img, fx + x, fy, shade(p.trim(), 1.3));
                    set(img, fx + x, fy + c.sy() - 1, shade(p.trim(), 1.3));
                }
            }
        }
        ImageIO.write(img, "png", file(ASSETS.resolve("textures/armor/" + p.id() + "_glowmask.png")));
    }

    // ------------------------------------------------------------------ empty structure for game tests

    /** Writes data/cosmocraft/structure/empty.nbt: an 8x20x8 structure with a single air block. */
    static void writeEmptyStructure() throws IOException {
        Path path = Path.of("src/main/resources/data/cosmocraft/structure/empty.nbt");
        Files.createDirectories(path.getParent());
        try (var out = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(Files.newOutputStream(path)))) {
            out.writeByte(10); // root compound
            out.writeUTF("");
            intTag(out, "DataVersion", 3955);
            intList(out, "size", 8, 20, 8);
            // palette: [{Name: "minecraft:air"}]
            out.writeByte(9);
            out.writeUTF("palette");
            out.writeByte(10);
            out.writeInt(1);
            out.writeByte(8);
            out.writeUTF("Name");
            out.writeUTF("minecraft:air");
            out.writeByte(0);
            // blocks: [{pos: [0,0,0], state: 0}]
            out.writeByte(9);
            out.writeUTF("blocks");
            out.writeByte(10);
            out.writeInt(1);
            intList(out, "pos", 0, 0, 0);
            intTag(out, "state", 0);
            out.writeByte(0);
            // entities: []
            out.writeByte(9);
            out.writeUTF("entities");
            out.writeByte(10);
            out.writeInt(0);
            out.writeByte(0); // end root
        }
    }

    static void intTag(java.io.DataOutputStream out, String name, int value) throws IOException {
        out.writeByte(3);
        out.writeUTF(name);
        out.writeInt(value);
    }

    static void intList(java.io.DataOutputStream out, String name, int... values) throws IOException {
        out.writeByte(9);
        out.writeUTF(name);
        out.writeByte(3);
        out.writeInt(values.length);
        for (int v : values) {
            out.writeInt(v);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("villagers")) {
            writeVillagers();
            return;
        }
        if (args.length > 0 && args[0].equals("bronze")) {
            writeBronzeSkins(); // only the Bronze Saint skins
            return;
        }
        writeEmptyStructure();
        writeParticles();
        writeEffects();
        int[][] uv = packUvs();
        writeModel(uv);
        writeArmorTextures(uv);
        writeItems();
        writeMasterSkin();
        writeGuideSkin();
        writeStatueSkin();
        writeEnemies();
        writeSaintSkins();
        writeBronzeSkins();
        writeVillagers();
        List<String> done = new ArrayList<>();
        done.add("model + " + PALETTES.size() + " armor textures + items + master skin");
        System.out.println("Generated: " + done);
        new Color(0); // keep java.desktop loaded
    }
}
