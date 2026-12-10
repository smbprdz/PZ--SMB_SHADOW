package com.simbaproduz.shadow.helicoptero;

import java.util.Locale;

public final class SelecaoFonte {
    public enum Fonte {
        NENHUMA,
        VEICULO,
        EVENTO
    }

    public static final String FRAGMENTO_NOME = "heli";
    public static final float DISTANCIA_AO_EVENTO_TILES = 12f;
    public static final float ALTURA_MIN_VEICULO_M = 3.0f;
    public static final double RETENCAO_VEICULO_S = 0.75;

    private Fonte atual = Fonte.NENHUMA;
    private double ultimoVeiculo = Double.NEGATIVE_INFINITY;

    public static boolean veiculoEhHelicoptero(String nomeScript, float alturaM, float distanciaAoEventoTiles,
            boolean eventoAtivo) {
        if (nomeScript != null && nomeScript.toLowerCase(Locale.ROOT).contains(FRAGMENTO_NOME)) {
            return true;
        }
        return eventoAtivo && distanciaAoEventoTiles <= DISTANCIA_AO_EVENTO_TILES && alturaM >= ALTURA_MIN_VEICULO_M;
    }

    public Fonte escolher(double agora, boolean veiculoPresente, boolean eventoAtivo) {
        if (veiculoPresente) {
            ultimoVeiculo = agora;
            atual = Fonte.VEICULO;
            return atual;
        }
        if (atual == Fonte.VEICULO && agora - ultimoVeiculo < RETENCAO_VEICULO_S) {
            return atual;
        }
        atual = eventoAtivo ? Fonte.EVENTO : Fonte.NENHUMA;
        return atual;
    }

    public Fonte atual() {
        return atual;
    }
}
