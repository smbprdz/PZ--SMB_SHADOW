package com.simbaproduz.shadow.ceu;

public final class EntradaCeu {
    public static final int MODO_ASTRONOMICO = 0;
    public static final int MODO_DIA_DO_JOGO = 1;

    public int ano = 1993;
    public int mes;
    public int dia = 1;
    public double hora = 12.0;
    public double latitude = 38.0;
    public double meioDia = 12.5;
    public double horasLuz = 12.0;
    public double neblina;
    public double chuva;
    public double neve;
    public double nuvem;
    public int faseLuaJogo = -1;
    public double moonFloat;
    public double pisoLuzNoite = 0.15;
    public int modoRelogio = MODO_ASTRONOMICO;
}
