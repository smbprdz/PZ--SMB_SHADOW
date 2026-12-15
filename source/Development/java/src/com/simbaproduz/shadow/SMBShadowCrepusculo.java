package com.simbaproduz.shadow;

import com.simbaproduz.shadow.ceu.SMBShadowCeu;

final class SMBShadowCrepusculo {
    static final double ELEVACAO_MINIMA = SMBShadowCeu.ELEVACAO_MINIMA_GRAUS;
    static final double ELEVACAO_SUAVE = 20.0;
    static final double RAMPA_GRAUS = 22.0;

    private SMBShadowCrepusculo() {
    }

    static double elevacao(double graus) {
        if (graus >= ELEVACAO_SUAVE) {
            return graus;
        }
        double faixa = ELEVACAO_SUAVE - ELEVACAO_MINIMA;
        return ELEVACAO_MINIMA + faixa * Math.exp((graus - ELEVACAO_SUAVE) / faixa);
    }

    static double forcaSol(double elevVerdadeira, double encoberto) {
        double t = elevVerdadeira / RAMPA_GRAUS;
        t = t < 0.0 ? 0.0 : (t > 1.0 ? 1.0 : t);
        return t * t * (3.0 - 2.0 * t) * encoberto;
    }

    static double leste(double elevGraus, double azimGraus) {
        return -SMBShadowCeu.ANDAR * Math.sin(Math.toRadians(azimGraus)) / Math.tan(Math.toRadians(elevGraus));
    }

    static double sul(double elevGraus, double azimGraus) {
        return SMBShadowCeu.ANDAR * Math.cos(Math.toRadians(azimGraus)) / Math.tan(Math.toRadians(elevGraus));
    }
}
