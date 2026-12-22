package dev.peri.tweaks.mixin.copycats;

import com.copycatsplus.copycats.foundation.copycat.model.assembly.neoforge.CopycatRenderContextNeoForge;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadAutoCull;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadManualCull;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadTransform;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.peri.tweaks.copycat.Frames;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** No seam in textures without a frame, for all pieces that are only cut and moved. docs/fixes.md, "Copycats have a seam". */
@Mixin(CopycatRenderContextNeoForge.class)
abstract class CopycatRenderContextMixin {
    @WrapOperation(method = "assembleQuad(Lcom/copycatsplus/copycats/foundation/copycat/model/assembly/neoforge/CopycatRenderContextNeoForge$CopycatBakedQuad;Ljava/util/List;Ljava/lang/String;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/phys/Vec3;Lcom/copycatsplus/copycats/foundation/copycat/model/assembly/AssemblyTransform;[Lcom/copycatsplus/copycats/foundation/copycat/model/assembly/quad/QuadTransform;)V",
            at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/foundation/model/BakedModelHelper;cropAndMove([ILnet/minecraft/client/renderer/texture/TextureAtlasSprite;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/phys/Vec3;)[I"))
    private static int[] peris_tweaks$cutInPlace(int[] vertices, TextureAtlasSprite sprite, AABB crop, Vec3 move, Operation<int[]> original,
            @Local(argsOnly = true) QuadTransform[] transforms) {
        AABB place = peris_tweaks$changesShape(transforms) || Frames.framed(vertices, sprite) ? null : Frames.inPlace(crop, move);
        return place == null ? original.call(vertices, sprite, crop, move) : original.call(vertices, sprite, place, Vec3.ZERO);
    }

    @Unique
    private static boolean peris_tweaks$changesShape(QuadTransform[] transforms) {
        for (QuadTransform transform : transforms) {
            if (!(transform instanceof QuadManualCull || transform instanceof QuadAutoCull)) {
                return true;
            }
        }
        return false;
    }
}
