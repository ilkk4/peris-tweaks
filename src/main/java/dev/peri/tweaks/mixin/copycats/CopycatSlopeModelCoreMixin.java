package dev.peri.tweaks.mixin.copycats;

import com.copycatsplus.copycats.content.copycat.slope.CopycatSlopeModelCore;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext;
import dev.peri.tweaks.copycat.SimpleModels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Slopes, vertical slopes and slope layers. docs/fixes.md, "Copycats have a seam". */
@Mixin(value = CopycatSlopeModelCore.class, remap = false)
abstract class CopycatSlopeModelCoreMixin {
    @Inject(method = "assembleSlope", at = @At("HEAD"), cancellable = true)
    private static void peris_tweaks$simpleWithoutFrame(CopycatRenderContext context, AssemblyTransform transform, double minHeight,
            double maxHeight, boolean enhanced, CallbackInfo ci) {
        if (enhanced && SimpleModels.split(context,
                (part, detailed) -> CopycatSlopeModelCore.assembleSlope(part, transform, minHeight, maxHeight, detailed))) {
            ci.cancel();
        }
    }
}
