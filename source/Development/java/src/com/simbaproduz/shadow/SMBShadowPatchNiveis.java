package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.IsoChunk", methodName = "invalidateRenderChunkLevels", strictMatch = true)
public final class SMBShadowPatchNiveis {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object chunk, @Patch.Argument(0) long flags) {
        SMBShadowEncaixe.niveis(chunk, flags);
    }
}
