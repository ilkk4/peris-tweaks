package dev.peri.tweaks.mixin.create.copycat;

import dev.peri.tweaks.copycat.FrameCache;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SpriteContents.class)
abstract class SpriteContentsMixin implements FrameCache {
    @Unique
    private volatile Map<Long, Boolean> peris_tweaks$frames;

    @Override
    public Map<Long, Boolean> peris_tweaks$frames() {
        Map<Long, Boolean> frames = peris_tweaks$frames;
        if (frames == null) {
            peris_tweaks$frames = frames = new ConcurrentHashMap<>(2); // Two threads at once only measure twice.
        }
        return frames;
    }
}
