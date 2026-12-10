package com.simbaproduz.shadow;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.characters.IsoPlayer;

@Patch(className = "zombie.iso.fboRenderChunk.FBORenderCell", methodName = "renderPlayer", strictMatch = true)
public final class SMBShadowPatchJogador {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) int indice, @Patch.Argument(1) IsoPlayer jogador) {
        SMBShadowEncaixe.jogador(jogador);
    }
}
