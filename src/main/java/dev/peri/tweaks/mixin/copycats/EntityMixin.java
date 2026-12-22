package dev.peri.tweaks.mixin.copycats;

import com.copycatsplus.copycats.content.copycat.slope.CopycatSlopeBlock;
import com.copycatsplus.copycats.content.copycat.slope_layer.CopycatSlopeLayerBlock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Lets a move climb more than one of a slope's small steps. docs/fixes.md, "Copycat slopes slow you down". */
@Mixin(Entity.class)
abstract class EntityMixin {
    @Shadow
    private Level level;

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract void setBoundingBox(AABB box);

    @Shadow
    private Vec3 collide(Vec3 motion) {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "collide", at = @At("RETURN"))
    private Vec3 peris_tweaks$climbOn(Vec3 moved, Vec3 motion) {
        if (moved.y <= 0 || motion.y > 0) {
            return moved; // Didn't step up onto anything.
        }
        double restX = motion.x - moved.x;
        double restZ = motion.z - moved.z;
        double rest = restX * restX + restZ * restZ;
        if (rest < 1e-8 || rest > 1) {
            return moved;
        }
        AABB box = getBoundingBox();
        AABB ahead = box.move(moved);
        if (!peris_tweaks$slopeAhead(ahead, restX, restZ)) {
            return moved;
        }
        // The same move again for the rest of the way, from where this step ended. It comes back here for the next step.
        setBoundingBox(ahead);
        try {
            return moved.add(collide(new Vec3(restX, 0, restZ)));
        } finally {
            setBoundingBox(box);
        }
    }

    @Unique
    private boolean peris_tweaks$slopeAhead(AABB box, double x, double z) {
        Block block = level.getBlockState(BlockPos.containing(
                Math.abs(x) < 1e-7 ? (box.minX + box.maxX) / 2 : x > 0 ? box.maxX + 0.01 : box.minX - 0.01,
                box.minY + 0.01,
                Math.abs(z) < 1e-7 ? (box.minZ + box.maxZ) / 2 : z > 0 ? box.maxZ + 0.01 : box.minZ - 0.01)).getBlock();
        return block instanceof CopycatSlopeBlock || block instanceof CopycatSlopeLayerBlock;
    }
}
