package com.simbaproduz.shadow.helicoptero;

public final class RumoColado {
    public static final double JANELA_S = 0.10;
    public static final double OMEGA_RAD_S = 20.0;
    public static final double GIRO_MAX_RAD_S = Math.toRadians(600.0);
    public static final double PARADO_Q_S = 0.5;
    public static final int SUBPASSOS = 4;
    private static final int CAPACIDADE = 128;

    private final double janela;
    private final double omega;
    private final double giroMax;
    private final double[] ht = new double[CAPACIDADE];
    private final double[] hx = new double[CAPACIDADE];
    private final double[] hy = new double[CAPACIDADE];
    private int cabeca;
    private int quantidade;
    private boolean valido;
    private double rumo;
    private double giro;
    private double tAnterior;

    public RumoColado() {
        this(JANELA_S, OMEGA_RAD_S, GIRO_MAX_RAD_S);
    }

    public RumoColado(double janela, double omega, double giroMax) {
        this.janela = janela;
        this.omega = omega;
        this.giroMax = giroMax;
    }

    public void reiniciar() {
        quantidade = 0;
        cabeca = 0;
        valido = false;
        giro = 0.0;
    }

    public boolean valido() {
        return valido;
    }

    public double rumo() {
        return rumo;
    }

    public double giro() {
        return giro;
    }

    public void alimentar(double agora, float x, float y) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            return;
        }
        double dtQuadro = quantidade == 0 ? 0.0 : Math.min(Math.max(agora - tAnterior, 0.0), 0.25);
        if (quantidade > 0 && agora <= ht[(cabeca - 1 + CAPACIDADE) % CAPACIDADE]) {
            return;
        }
        tAnterior = agora;
        ht[cabeca] = agora;
        hx[cabeca] = x;
        hy[cabeca] = y;
        cabeca = (cabeca + 1) % CAPACIDADE;
        quantidade = Math.min(quantidade + 1, CAPACIDADE);
        int velho = -1;
        for (int i = 1; i < quantidade; i++) {
            int k = (cabeca - 1 - i + CAPACIDADE) % CAPACIDADE;
            velho = k;
            if (agora - ht[k] >= janela) {
                break;
            }
        }
        if (velho < 0) {
            return;
        }
        double dt = agora - ht[velho];
        if (dt < janela * 0.5) {
            return;
        }
        double vx = (x - hx[velho]) / dt;
        double vy = (y - hy[velho]) / dt;
        if (Math.hypot(vx, vy) <= PARADO_Q_S) {
            giro = 0.0;
            return;
        }
        double alvo = Math.atan2(vy, vx);
        if (!valido) {
            rumo = alvo;
            giro = 0.0;
            valido = true;
            return;
        }
        double erro = angulo(alvo - rumo);
        double h = dtQuadro / SUBPASSOS;
        for (int i = 0; i < SUBPASSOS; i++) {
            giro += (omega * omega * erro - 2.0 * omega * giro) * h;
            giro = Math.min(Math.max(giro, -giroMax), giroMax);
            rumo += giro * h;
            erro -= giro * h;
        }
        rumo = angulo(rumo);
    }

    public static double angulo(double a) {
        double r = a;
        while (r > Math.PI) {
            r -= 2.0 * Math.PI;
        }
        while (r < -Math.PI) {
            r += 2.0 * Math.PI;
        }
        return r;
    }
}
