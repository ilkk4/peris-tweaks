package dev.peri.tweaks.mixin.create.copycat;

import com.simibubi.create.foundation.model.BakedModelHelper;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import dev.peri.tweaks.copycat.PartialTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cuts faces that show part of a texture without garbling them. docs/fixes.md, "Copycats garble textures". */
@Mixin(value = BakedModelHelper.class, remap = false)
abstract class BakedModelHelperMixin {
    @Inject(method = "cropAndMove([ILnet/minecraft/client/renderer/texture/TextureAtlasSprite;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/phys/Vec3;)[I",
            at = @At("HEAD"), cancellable = true)
    private static void peris_tweaks$cropPartialTexture(int[] vertexData, TextureAtlasSprite sprite, AABB crop, Vec3 move,
            CallbackInfoReturnable<int[]> cir) {
        Vec3 p0 = BakedQuadHelper.getXYZ(vertexData, 0);
        Vec3 p1 = BakedQuadHelper.getXYZ(vertexData, 1);
        Vec3 p3 = BakedQuadHelper.getXYZ(vertexData, 3);
        PartialTexture texture = PartialTexture.of(sprite,
                p0.x, p0.y, p0.z, BakedQuadHelper.getU(vertexData, 0), BakedQuadHelper.getV(vertexData, 0),
                p1.x, p1.y, p1.z, BakedQuadHelper.getU(vertexData, 1), BakedQuadHelper.getV(vertexData, 1),
                p3.x, p3.y, p3.z, BakedQuadHelper.getU(vertexData, 3), BakedQuadHelper.getV(vertexData, 3));
        if (texture == null) {
            return;
        }
        int[] cut = vertexData.clone();
        for (int i = 0; i < 4; i++) {
            Vec3 from = BakedQuadHelper.getXYZ(cut, i);
            Vec3 to = new Vec3(Mth.clamp(from.x, crop.minX, crop.maxX), Mth.clamp(from.y, crop.minY, crop.maxY),
                    Mth.clamp(from.z, crop.minZ, crop.maxZ));
            double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
            BakedQuadHelper.setU(cut, i, BakedQuadHelper.getU(cut, i) + texture.u(dx, dy, dz));
            BakedQuadHelper.setV(cut, i, BakedQuadHelper.getV(cut, i) + texture.v(dx, dy, dz));
            BakedQuadHelper.setXYZ(cut, i, to.add(move));
        }
        cir.setReturnValue(cut);
    }
}
