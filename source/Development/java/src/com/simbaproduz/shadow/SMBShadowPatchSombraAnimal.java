package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.animals.IsoAnimal", methodName = "renderShadow", strictMatch = true)
public final class SMBShadowPatchSombraAnimal {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object animal, @Patch.Argument(0) float x, @Patch.Argument(1) float y,
            @Patch.Argument(2) float z) {
        SMBShadowEncaixe.sombraAnimal(animal);
    }
}
