package dev.peri.tweaks.copycat;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * How texture coordinates run over a rectangular face, for faces that show only part of their texture (or repeat it
 * unevenly). Create and Copycats+ round that to whole textures per block, which is exact for vanilla models.
 */
public final class PartialTexture {
    private static final double TOLERANCE = 1 / 32.0;

    private final double ux, uy, uz, vx, vy, vz;

    private PartialTexture(double ux, double uy, double uz, double vx, double vy, double vz) {
        this.ux = ux;
        this.uy = uy;
        this.uz = uz;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }

    /**
     * From three corners in vertex order (1 and 3 are the neighbours of 0).
     *
     * @return null when the face shows whole textures, so that rounding is right, or isn't a rectangle
     */
    public static PartialTexture of(TextureAtlasSprite sprite,
            double x0, double y0, double z0, float u0, float v0,
            double x1, double y1, double z1, float u1, float v1,
            double x3, double y3, double z3, float u3, float v3) {
        double ax = x1 - x0, ay = y1 - y0, az = z1 - z0;
        double bx = x3 - x0, by = y3 - y0, bz = z3 - z0;
        double a2 = ax * ax + ay * ay + az * az;
        double b2 = bx * bx + by * by + bz * bz;
        if (a2 < 1e-6 || b2 < 1e-6) {
            return null;
        }
        double a = Math.sqrt(a2), b = Math.sqrt(b2);
        double width = sprite.getU1() - sprite.getU0(), height = sprite.getV1() - sprite.getV0();
        double ua = u1 - u0, va = v1 - v0, ub = u3 - u0, vb = v3 - v0;
        if (whole(ua / width / a) && whole(va / height / a) && whole(ub / width / b) && whole(vb / height / b)) {
            return null;
        }
        if (Math.abs(ax * bx + ay * by + az * bz) > 1e-3 * a * b) {
            return null;
        }
        ua /= a2;
        va /= a2;
        ub /= b2;
        vb /= b2;
        return new PartialTexture(ax * ua + bx * ub, ay * ua + by * ub, az * ua + bz * ub,
                ax * va + bx * vb, ay * va + by * vb, az * va + bz * vb);
    }

    private static boolean whole(double texturesPerBlock) {
        return Math.abs(texturesPerBlock - Math.rint(texturesPerBlock)) < TOLERANCE;
    }

    /** The change in u (on the atlas) for a corner moved this far. */
    public float u(double dx, double dy, double dz) {
        return (float) (ux * dx + uy * dy + uz * dz);
    }

    public float v(double dx, double dy, double dz) {
        return (float) (vx * dx + vy * dy + vz * dz);
    }
}
