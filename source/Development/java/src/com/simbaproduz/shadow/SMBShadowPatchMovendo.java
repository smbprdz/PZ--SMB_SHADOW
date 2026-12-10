package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderMovingObjects", strictMatch = true)
public final class SMBShadowPatchMovendo {
    @Patch.OnEnter
    public static void entrar() {
        SMBShadowEncaixe.entrarMovendo();
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair() {
        SMBShadowEncaixe.sairMovendo();
    }
}
