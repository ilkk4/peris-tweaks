package dev.peri.tweaks.mixin.copycats;

import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableQuad;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.MutableVec3;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.quad.QuadUVUpdate;
import dev.peri.tweaks.copycat.PartialTexture;
import java.util.List;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same rounding again, for the sides of slopes. docs/fixes.md, "Copycats garble textures". */
@Mixin(value = QuadUVUpdate.class, remap = false)
abstract class QuadUVUpdateMixin {
    @Inject(method = "updateUV", at = @At("HEAD"), cancellable = true)
    private static void peris_tweaks$updatePartialTexture(MutableQuad quad, TextureAtlasSprite sprite, List<MutableVec3> before,
            CallbackInfo ci) {
        MutableVec3 p0 = before.get(0), p1 = before.get(1), p3 = before.get(3);
        var c0 = quad.vertices.get(0).uv;
        var c1 = quad.vertices.get(1).uv;
        var c3 = quad.vertices.get(3).uv;
        PartialTexture texture = PartialTexture.of(sprite, p0.x, p0.y, p0.z, c0.u, c0.v, p1.x, p1.y, p1.z, c1.u, c1.v,
                p3.x, p3.y, p3.z, c3.u, c3.v);
        if (texture == null) {
            return;
        }
        for (int i = 0; i < 4; i++) {
            MutableVec3 from = before.get(i);
            var vertex = quad.vertices.get(i);
            double dx = vertex.xyz.x - from.x, dy = vertex.xyz.y - from.y, dz = vertex.xyz.z - from.z;
            vertex.uv.u += texture.u(dx, dy, dz);
            vertex.uv.v += texture.v(dx, dy, dz);
        }
        ci.cancel();
    }
}
