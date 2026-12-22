package dev.peri.tweaks.copycat;

import java.util.Map;

/** On every sprite: which parts of it have a frame, by the packed part. Goes away with the sprite on a resource reload. */
public interface FrameCache {
    Map<Long, Boolean> peris_tweaks$frames();
}
