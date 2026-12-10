package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderShadows", methodName = "endRender", strictMatch = true)
public final class SMBShadowPatchFimDoMundo {
    @Patch.OnEnter
    public static void entrar() {
        SMBShadowEncaixe.fimDoMundo();
    }
}
