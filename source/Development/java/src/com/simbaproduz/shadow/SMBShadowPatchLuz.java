package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.iso.LightingJNI$JNILighting", methodName = "updateFBORenderChunk", strictMatch = true)
public final class SMBShadowPatchLuz {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object luz, @Patch.Local("smbShadowTick") int antes) {
        antes = SMBShadowEncaixe.luzAntes(luz);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object luz, @Patch.Local("smbShadowTick") int antes) {
        SMBShadowEncaixe.luzDepois(luz, antes);
    }
}
