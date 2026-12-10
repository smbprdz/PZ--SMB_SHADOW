package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.textures.Texture;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderShadows", methodName = "addShadow", strictMatch = true)
public final class SMBShadowPatchMancha {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) float ox, @Patch.Argument(1) float oy, @Patch.Argument(2) float oz,
            @Patch.Argument(3) float x0, @Patch.Argument(4) float y0, @Patch.Argument(5) float x1, @Patch.Argument(6) float y1,
            @Patch.Argument(7) float x2, @Patch.Argument(8) float y2, @Patch.Argument(9) float x3, @Patch.Argument(10) float y3,
            @Patch.Argument(11) float r, @Patch.Argument(12) float g, @Patch.Argument(13) float b,
            @Patch.Argument(value = 14, readOnly = false) float a, @Patch.Argument(15) Texture textura,
            @Patch.Argument(16) boolean veiculo) {
        a = SMBShadowEncaixe.mancha(ox, oy, oz, x0, y0, x1, y1, x2, y2, x3, y3, a, veiculo);
    }
}
