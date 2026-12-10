package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.characters.IsoGameCharacter", methodName = "renderShadow", strictMatch = true)
public final class SMBShadowPatchSombraPersonagem {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object personagem, @Patch.Argument(0) float x, @Patch.Argument(1) float y,
            @Patch.Argument(2) float z) {
        SMBShadowEncaixe.sombraPersonagem(personagem);
    }
}
