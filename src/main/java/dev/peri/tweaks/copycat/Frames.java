package dev.peri.tweaks.copycat;

import com.simibubi.create.foundation.model.BakedQuadHelper;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tells textures with a frame around them (casings, glass, log ends) from those without (cobblestone, bricks, planks).
 * Copycats cut pieces from opposite ends of a texture to keep its frame; without a frame that only leaves a seam.
 */
public final class Frames {
    /** How far the edge has to stand out from the inside, in standard deviations. Tuned on Alacrity and vanilla. */
    private static final double THRESHOLD = 1;
    private static final double EPSILON = 1e-4;

    private Frames() {
    }

    /** Whether the part of the texture that this whole face shows has a frame on all four sides. */
    public static boolean framed(int[] vertices, TextureAtlasSprite sprite) {
        float minU = Float.MAX_VALUE, minV = Float.MAX_VALUE, maxU = -Float.MAX_VALUE, maxV = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            float u = BakedQuadHelper.getU(vertices, i), v = BakedQuadHelper.getV(vertices, i);
            minU = Math.min(minU, u);
            maxU = Math.max(maxU, u);
            minV = Math.min(minV, v);
            maxV = Math.max(maxV, v);
        }
        SpriteContents contents = sprite.contents();
        float width = contents.width() / (sprite.getU1() - sprite.getU0());
        float height = contents.height() / (sprite.getV1() - sprite.getV0());
        int x0 = Mth.clamp(Math.round((minU - sprite.getU0()) * width), 0, contents.width());
        int x1 = Mth.clamp(Math.round((maxU - sprite.getU0()) * width), 0, contents.width());
        int y0 = Mth.clamp(Math.round((minV - sprite.getV0()) * height), 0, contents.height());
        int y1 = Mth.clamp(Math.round((maxV - sprite.getV0()) * height), 0, contents.height());
        long part = (long) x0 << 48 | (long) y0 << 32 | (long) x1 << 16 | y1;
        var known = ((FrameCache) contents).peris_tweaks$frames();
        Boolean framed = known.get(part);
        if (framed == null) {
            framed = measure(sprite, x0, y0, x1 - x0, y1 - y0);
            known.put(part, framed);
        }
        return framed;
    }

    /** The place a piece ends up at, if it can be cut from right there; null when it reaches out of the block. */
    public static AABB inPlace(AABB crop, Vec3 move) {
        AABB place = crop.move(move);
        return place.minX < -EPSILON || place.minY < -EPSILON || place.minZ < -EPSILON
                || place.maxX > 1 + EPSILON || place.maxY > 1 + EPSILON || place.maxZ > 1 + EPSILON ? null : place;
    }

    private static boolean measure(TextureAtlasSprite sprite, int x0, int y0, int width, int height) {
        if (width < 8 || height < 8) {
            return true; // Too little to tell: leave it as it was.
        }
        try {
            float[][] pixels = new float[3][width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int abgr = sprite.getPixelRGBA(0, x0 + x, y0 + y);
                    float alpha = (abgr >>> 24) / 255f;
                    int r = abgr & 255, g = abgr >> 8 & 255, b = abgr >> 16 & 255;
                    pixels[0][y * width + x] = (r + g + b) / 3f * alpha;
                    pixels[1][y * width + x] = (r - b) * alpha;
                    pixels[2][y * width + x] = 255 * alpha;
                }
            }
            for (int side = 0; side < 4; side++) {
                if (!edgeStandsOut(pixels, width, height, side)) {
                    return false;
                }
            }
            return true;
        } catch (IllegalStateException | IllegalArgumentException e) {
            return true; // The picture is gone from memory.
        }
    }

    /** Compares the outermost and the next sixteenth along one side with the fourth to sixth, pixel by pixel along it. */
    private static boolean edgeStandsOut(float[][] pixels, int width, int height, int side) {
        boolean vertical = side >= 2;
        int length = vertical ? height : width;
        int depth = vertical ? width : height;
        double sixteenth = depth / 16.0;
        int line = Math.max(1, (int) Math.round(sixteenth));
        int from = length / 8, to = length - length / 8;
        for (float[] channel : pixels) {
            for (int k = 0; k < 2; k++) {
                int start = (int) Math.round(k * sixteenth);
                int innerStart = (int) Math.round(3 * sixteenth), innerEnd = Math.max(innerStart + 1, (int) Math.round(6 * sixteenth));
                double sum = 0, squares = 0;
                for (int along = from; along < to; along++) {
                    double difference = mean(channel, width, height, side, along, start, start + line)
                            - mean(channel, width, height, side, along, innerStart, innerEnd);
                    sum += difference;
                    squares += difference * difference;
                }
                double mean = sum / (to - from);
                double deviation = Math.sqrt(Math.max(0, squares / (to - from) - mean * mean));
                if (Math.abs(mean) / (deviation + 3) > THRESHOLD) {
                    return true;
                }
            }
        }
        return false;
    }

    private static double mean(float[] channel, int width, int height, int side, int along, int start, int end) {
        double sum = 0;
        for (int in = start; in < end; in++) {
            sum += switch (side) {
                case 0 -> channel[in * width + along];
                case 1 -> channel[(height - 1 - in) * width + along];
                case 2 -> channel[along * width + in];
                default -> channel[along * width + width - 1 - in];
            };
        }
        return sum / (end - start);
    }
}
