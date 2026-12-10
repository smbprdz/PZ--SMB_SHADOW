package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.vehicles.BaseVehicle", methodName = "renderShadow", strictMatch = true)
public final class SMBShadowPatchSombraVeiculo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object veiculo) {
        SMBShadowEncaixe.sombraVeiculo(veiculo);
    }
}
