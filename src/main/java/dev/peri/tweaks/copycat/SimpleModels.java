package dev.peri.tweaks.copycat;

import com.copycatsplus.copycats.foundation.copycat.model.assembly.CopycatRenderContext;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.neoforge.CopycatRenderContextNeoForge;
import com.copycatsplus.copycats.foundation.copycat.model.assembly.neoforge.CopycatRenderContextNeoForge.CopycatBakedQuad;
import java.util.ArrayList;
import java.util.List;

/**
 * Copycats+ has two models for slopes and stairs: a simple one, and an "enhanced" one that keeps a texture's frame and
 * pays with seams. Draws the faces without a frame with the simple one and the others with the enhanced one.
 */
public final class SimpleModels {
    public interface Model {
        void assemble(CopycatRenderContext context, boolean enhanced);
    }

    private SimpleModels() {
    }

    /** @return false when every face has a frame, and the enhanced model can go ahead as it is */
    public static boolean split(CopycatRenderContext context, Model model) {
        if (!(context instanceof CopycatRenderContextNeoForge whole)) {
            return false;
        }
        List<CopycatBakedQuad> framed = new ArrayList<>(), plain = new ArrayList<>();
        for (CopycatBakedQuad quad : whole.source()) {
            (Frames.framed(quad.getVertices(), quad.getSprite()) ? framed : plain).add(quad);
        }
        if (plain.isEmpty()) {
            return false;
        }
        model.assemble(new CopycatRenderContextNeoForge(plain, whole.destination(), whole.key()), false);
        if (!framed.isEmpty()) {
            model.assemble(new CopycatRenderContextNeoForge(framed, whole.destination(), whole.key()), true);
        }
        return true;
    }
}
