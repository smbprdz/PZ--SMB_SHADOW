package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderPlayers", strictMatch = true)
public final class SMBShadowPatchCorpos {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) int jogador) {
        SMBShadowEncaixe.corpos();
    }
}
