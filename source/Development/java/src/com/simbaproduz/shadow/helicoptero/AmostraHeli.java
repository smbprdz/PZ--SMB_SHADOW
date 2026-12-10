package com.simbaproduz.shadow.helicoptero;

public final class AmostraHeli {
    public boolean ativo;
    public int estado;
    public float x;
    public float y;

    public void copiar(AmostraHeli outra) {
        ativo = outra.ativo;
        estado = outra.estado;
        x = outra.x;
        y = outra.y;
    }

    public void limpar() {
        ativo = false;
        estado = 0;
        x = 0f;
        y = 0f;
    }
}
