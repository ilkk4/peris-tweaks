package dev.peri.tweaks.mixin.create.copycat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.decoration.copycat.CopycatPanelModel;
import com.simibubi.create.content.decoration.copycat.CopycatStepModel;
import dev.peri.tweaks.copycat.Frames;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create's panel and step: no seam in textures without a frame. docs/fixes.md, "Copycats have a seam". */
@Mixin({CopycatPanelModel.class, CopycatStepModel.class})
abstract class CopycatPieceMixin {
    @WrapOperation(method = "getCroppedQuads", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/foundation/model/BakedModelHelper;cropAndMove([ILnet/minecraft/client/renderer/texture/TextureAtlasSprite;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/phys/Vec3;)[I"))
    private int[] peris_tweaks$cutInPlace(int[] vertices, TextureAtlasSprite sprite, AABB crop, Vec3 move, Operation<int[]> original) {
        AABB place = Frames.framed(vertices, sprite) ? null : Frames.inPlace(crop, move);
        return place == null ? original.call(vertices, sprite, crop, move) : original.call(vertices, sprite, place, Vec3.ZERO);
    }
}
