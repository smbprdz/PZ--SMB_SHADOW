package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.iso.PlayerCamera;

@Patch(className = "zombie.iso.PlayerCamera", methodName = "center", strictMatch = true)
public final class SMBShadowPatchCentro {
    @Patch.OnEnter
    public static void entrar(@Patch.This PlayerCamera camera) {
        SMBShadowEncaixe.centro(camera);
    }
}
