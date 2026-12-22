package dev.peri.tweaks.mixin.copycats;

import com.copycatsplus.copycats.content.copycat.stairs.CopycatStairsModelCore;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.AssemblyTransform;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext;
import dev.peri.tweaks.copycat.SimpleModels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stairs and vertical stairs. docs/fixes.md, "Copycats have a seam". */
@Mixin(value = CopycatStairsModelCore.class, remap = false)
abstract class CopycatStairsModelCoreMixin {
    @Inject(method = "assembleStraight", at = @At("HEAD"), cancellable = true)
    private static void peris_tweaks$simpleStraight(CopycatRenderContext context, AssemblyTransform transform, boolean enhanced, CallbackInfo ci) {
        if (enhanced && SimpleModels.split(context, (part, detailed) -> CopycatStairsModelCore.assembleStraight(part, transform, detailed))) {
            ci.cancel();
        }
    }

    @Inject(method = "assembleInnerLeft", at = @At("HEAD"), cancellable = true)
    private static void peris_tweaks$simpleInner(CopycatRenderContext context, AssemblyTransform transform, boolean enhanced, CallbackInfo ci) {
        if (enhanced && SimpleModels.split(context, (part, detailed) -> CopycatStairsModelCore.assembleInnerLeft(part, transform, detailed))) {
            ci.cancel();
        }
    }

    @Inject(method = "assembleOuterLeft", at = @At("HEAD"), cancellable = true)
    private static void peris_tweaks$simpleOuter(CopycatRenderContext context, AssemblyTransform transform, boolean enhanced, CallbackInfo ci) {
        if (enhanced && SimpleModels.split(context, (part, detailed) -> CopycatStairsModelCore.assembleOuterLeft(part, transform, detailed))) {
            ci.cancel();
        }
    }
}
