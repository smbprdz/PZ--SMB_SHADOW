package com.simbaproduz.shadow;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SMBShadowEntrada.iniciar();
        LuaNaHora.entregar("[SMB SHADOW] ", SMBShadowEntrada.class, new SMBShadowCamera(), new SMBShadowLua());
    }
}
