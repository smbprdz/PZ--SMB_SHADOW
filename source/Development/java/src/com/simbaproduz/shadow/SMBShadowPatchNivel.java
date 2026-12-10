package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoChunk", methodName = "invalidateRenderChunkLevel", strictMatch = true)
public final class SMBShadowPatchNivel {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object chunk, @Patch.Argument(0) int nivel, @Patch.Argument(1) long flags) {
        SMBShadowEncaixe.nivel(chunk, nivel, flags);
    }
}
