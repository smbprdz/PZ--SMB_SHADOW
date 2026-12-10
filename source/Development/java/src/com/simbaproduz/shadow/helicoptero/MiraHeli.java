package com.simbaproduz.shadow.helicoptero;

public final class MiraHeli {
    public static final double SUAVIDADE_S = 0.8;
    public static final double ACEL_MAX_Q_S2 = 40.0;
    public static final double TRANCO_MAX_Q_S3 = 400.0;
    public static final double GIRO_MAX_RAD_S = Math.toRadians(90.0);
    public static final double ACEL_GIRO_MAX_RAD_S2 = Math.toRadians(600.0);
    public static final double GANHO_GIRO_1_S = 6.0;
    public static final double RAIO_RONDA_Q = 10.0;
    public static final double OMEGA_RAIO_RAD_S = 4.0;
    public static final double MIRA_ATE_Q = 60.0;
    public static final double SEGUE_DESDE_Q = 90.0;
    public static final double JANELA_S = 0.2;
    public static final double CAIXA_DICA_Q = 110.0;
    public static final double TAU_CENTRO_S = 10.0;
    public static final int SUBPASSOS = 4;
    public static final double FREIO_Q_S2 = 8.0;
    public static final double MACIO_TAU_S = 1.6;
    public static final double MACIO_PUXA_1_S = 0.3;
    public static final double MACIO_VEL_MAX_Q_S = 12.0;
    public static final double MACIO_FREIO_Q_S2 = 4.0;
    public static final double VEL_CHEGADA_Q_S = 35.0;
    public static final double SEGURA_ENTRA_Q = 10.0;
    public static final double SEGURA_SAI_Q = 14.0;
    public static final int PERFIL_A = 0;
    public static final int PERFIL_B = 1;
    public static final int PERFIL_C = 2;
    public static final int PERFIL_D = 3;
    public static final int PERFIL_F = 5;
    public static final double PERTO_ATE_Q = 40.0;
    public static final double LONGE_DESDE_Q = 110.0;
    public static final double POLAR_FATOR = 0.4;
    public static final double POLAR_DIRECAO_S = 0.8;
    public static final double POLAR_RAIO_S = 1.6;
    public static final double POLAR_VEL_TANG_Q_S = 8.0;
    public static final double POLAR_ACEL_LATERAL_Q_S2 = 6.0;
    public static final double POLAR_SOLTA_ATE_Q = 6.0;
    public static final double POLAR_FIRME_DESDE_Q = 15.0;
    public static final double POLAR_SAIDA_DE_Q_S = 14.0;
    public static final double POLAR_SAIDA_ATE_Q_S = 20.0;
    public static final double POLAR_SAIDA_VEL_MIN = 0.2;
    public static final double POLAR_ACOPLA_DE_Q = 20.0;
    public static final double POLAR_ACOPLA_ATE_Q = 30.0;
    public static final double POLAR_SEGURA_ENTRA_Q = 4.0;
    public static final double POLAR_SEGURA_SAI_Q = 7.0;
    public static final double POLAR_TROCA_S = 2.0;
    public static final double POLAR_CENTRO_S = 0.8;
    public static final double LENTO_TAU_S = 2.4;
    public static final double LENTO_PUXA_1_S = 0.2;
    public static final double LENTO_VEL_MAX_Q_S = 8.0;
    public static final double LENTO_FREIO_Q_S2 = 1.5;
    public static final double LENTO_GIRO_MAX_RAD_S = Math.toRadians(50.0);
    public static final double LENTO_ACEL_GIRO_RAD_S2 = Math.toRadians(200.0);
    public static final double LENTO_GANHO_GIRO_1_S = 3.0;
    private static final int CAPACIDADE = 128;

    private double suavidade;
    private double acelMax;
    private double giroMax;
    private int perfil = PERFIL_C;
    private boolean segurando;
    private double tauMacio = MACIO_TAU_S;
    private double puxaMacio = MACIO_PUXA_1_S;
    private double velMacio = MACIO_VEL_MAX_Q_S;
    private double freioMacio = MACIO_FREIO_Q_S2;
    private double acelGiro = ACEL_GIRO_MAX_RAD_S2;
    private double ganhoGiro = GANHO_GIRO_1_S;
    private boolean polarValido;
    private double fTh;
    private double fOm;
    private double fRho;
    private double fVr;
    private double saidaPolar;
    private double trocaT;
    private double tx;
    private double ty;
    private double tvx;
    private double tvy;
    private double pnx;
    private double pny;
    private double tInicio;
    private double jcx;
    private double jcy;
    private double jcvx;
    private double jcvy;
    private final double[] ht = new double[CAPACIDADE];
    private final double[] hx = new double[CAPACIDADE];
    private final double[] hy = new double[CAPACIDADE];
    private int cabeca;
    private int quantidade;
    private boolean iniciado;
    private double tAnterior;
    private double px;
    private double py;
    private double vx;
    private double vy;
    private double ax;
    private double ay;
    private double svx;
    private double svy;
    private double sax;
    private double say;
    private double rumo;
    private double giro;
    private double cx;
    private double cy;
    private boolean centroValido;
    private double alvoX;
    private double alvoY;
    private double aceleracao;
    private double peso;

    public MiraHeli() {
        this(SUAVIDADE_S, ACEL_MAX_Q_S2, GIRO_MAX_RAD_S);
        perfil(PERFIL_C);
    }

    public MiraHeli(double suavidade, double acelMax, double giroMax) {
        this.suavidade = suavidade;
        this.acelMax = acelMax;
        this.giroMax = giroMax;
    }

    public void perfil(int novo) {
        perfil = novo;
        boolean lento = novo == PERFIL_D;
        boolean pontaLenta = lento || novo == PERFIL_F;
        suavidade = novo == PERFIL_A ? 0.5 : SUAVIDADE_S;
        acelMax = ACEL_MAX_Q_S2;
        giroMax = pontaLenta ? LENTO_GIRO_MAX_RAD_S : GIRO_MAX_RAD_S;
        tauMacio = lento ? LENTO_TAU_S : MACIO_TAU_S;
        puxaMacio = lento ? LENTO_PUXA_1_S : MACIO_PUXA_1_S;
        velMacio = lento ? LENTO_VEL_MAX_Q_S : MACIO_VEL_MAX_Q_S;
        freioMacio = lento ? LENTO_FREIO_Q_S2 : MACIO_FREIO_Q_S2;
        acelGiro = pontaLenta ? LENTO_ACEL_GIRO_RAD_S2 : ACEL_GIRO_MAX_RAD_S2;
        ganhoGiro = pontaLenta ? LENTO_GANHO_GIRO_1_S : GANHO_GIRO_1_S;
        if (novo != PERFIL_F) {
            polarValido = false;
        }
    }

    private boolean macio() {
        return perfil == PERFIL_C || perfil == PERFIL_D;
    }

    public int perfil() {
        return perfil;
    }

    public void reiniciar() {
        quantidade = 0;
        cabeca = 0;
        iniciado = false;
        centroValido = false;
    }

    public boolean iniciado() {
        return iniciado;
    }

    public double x() {
        return px;
    }

    public double y() {
        return py;
    }

    public double rumo() {
        return rumo;
    }

    public double giro() {
        return giro;
    }

    public double vx() {
        return vx;
    }

    public double vy() {
        return vy;
    }

    public double velocidade() {
        return Math.hypot(vx, vy);
    }

    public double aceleracao() {
        return aceleracao;
    }

    public double alvoX() {
        return alvoX;
    }

    public double alvoY() {
        return alvoY;
    }

    public double pesoMira() {
        return peso;
    }

    public void alimentar(double agora, float x, float y, float dicaX, float dicaY) {
        if (!Float.isFinite(x) || !Float.isFinite(y)) {
            return;
        }
        if (quantidade > 0 && agora <= ht[(cabeca - 1 + CAPACIDADE) % CAPACIDADE]) {
            return;
        }
        ht[cabeca] = agora;
        hx[cabeca] = x;
        hy[cabeca] = y;
        cabeca = (cabeca + 1) % CAPACIDADE;
        quantidade = Math.min(quantidade + 1, CAPACIDADE);
        double rvx = 0.0;
        double rvy = 0.0;
        int velho = -1;
        for (int i = 1; i < quantidade; i++) {
            int k = (cabeca - 1 - i + CAPACIDADE) % CAPACIDADE;
            velho = k;
            if (agora - ht[k] >= JANELA_S) {
                break;
            }
        }
        if (velho >= 0 && agora - ht[velho] > JANELA_S * 0.5) {
            double dt = agora - ht[velho];
            rvx = (x - hx[velho]) / dt;
            rvy = (y - hy[velho]) / dt;
        }
        if (!iniciado) {
            px = x;
            py = y;
            vx = rvx;
            vy = rvy;
            svx = rvx;
            svy = rvy;
            ax = 0.0;
            ay = 0.0;
            sax = 0.0;
            say = 0.0;
            giro = 0.0;
            rumo = Math.hypot(rvx, rvy) > 0.5 ? Math.atan2(rvy, rvx) : rumo;
            cx = x;
            cy = y;
            polarValido = false;
            centroValido = true;
            iniciado = true;
            tInicio = agora;
            tAnterior = agora;
            return;
        }
        double dtQuadro = Math.min(Math.max(agora - tAnterior, 0.0), 0.25);
        tAnterior = agora;
        if (dtQuadro <= 0.0) {
            return;
        }
        double kc = 1.0 - Math.exp(-dtQuadro / TAU_CENTRO_S);
        cx += (x - cx) * kc;
        cy += (y - cy) * kc;
        boolean dica = Float.isFinite(dicaX) && Float.isFinite(dicaY) && Math.abs(dicaX - x) <= CAIXA_DICA_Q && Math.abs(dicaY - y) <= CAIXA_DICA_Q;
        alvoX = dica ? dicaX : cx;
        alvoY = dica ? dicaY : cy;
        double h = dtQuadro / SUBPASSOS;
        boolean polar = perfil == PERFIL_F && Float.isFinite(dicaX) && Float.isFinite(dicaY);
        if (polar && agora - tInicio < JANELA_S + 0.05) {
            polarValido = false;
            saidaPolar = 0.0;
            passoCartesiano(x, y, rvx, rvy, dica, h);
        } else if (polar) {
            alvoX = dicaX;
            alvoY = dicaY;
            passoPolar(x, y, dicaX, dicaY, dtQuadro, h);
        } else {
            polarValido = false;
            saidaPolar = 0.0;
            passoCartesiano(x, y, rvx, rvy, dica, h);
        }
        aceleracao = Math.hypot(ax, ay);
        nariz(dica || polar, h);
    }

    private void passoCartesiano(float x, float y, double rvx, double rvy, boolean dica, double h) {
        double wv = 2.0 / suavidade;
        double wp = 1.6 / suavidade;
        double trancoPasso = TRANCO_MAX_Q_S3 * h;
        double dax = alvoX - px;
        double day = alvoY - py;
        double dra = Math.hypot(dax, day);
        double bx = rvx;
        double by = rvy;
        double gx = rvx + puxaMacio * (x - px);
        double gy = rvy + puxaMacio * (y - py);
        if (dica && dra > 1e-6) {
            double ux = dax / dra;
            double uy = day / dra;
            double vt = bx * ux + by * uy;
            double lim = Math.sqrt(2.0 * FREIO_Q_S2 * Math.max(0.0, dra - RAIO_RONDA_Q));
            if (vt > lim) {
                bx -= (vt - lim) * ux;
                by -= (vt - lim) * uy;
            }
            double gt = gx * ux + gy * uy;
            double limC = Math.sqrt(2.0 * freioMacio * Math.max(0.0, dra - RAIO_RONDA_Q));
            if (gt > limC) {
                gx -= (gt - limC) * ux;
                gy -= (gt - limC) * uy;
            }
        }
        double vmEf = dica ? velMacio + (VEL_CHEGADA_Q_S - velMacio) * suave(MIRA_ATE_Q, SEGUE_DESDE_Q, dra) : VEL_CHEGADA_Q_S;
        double ng = Math.hypot(gx, gy);
        if (ng > 1e-6) {
            double f = vmEf * Math.tanh(ng / vmEf) / ng;
            gx *= f;
            gy *= f;
        }
        double wc = 2.0 / tauMacio;
        for (int i = 0; i < SUBPASSOS; i++) {
            double asdx = wv * wv * (bx - svx) - 2.0 * wv * sax;
            double asdy = wv * wv * (by - svy) - 2.0 * wv * say;
            sax += asdx * h;
            say += asdy * h;
            svx += sax * h;
            svy += say * h;
            if (macio()) {
                ax += (wc * wc * (gx - vx) - 2.0 * wc * ax) * h;
                ay += (wc * wc * (gy - vy) - 2.0 * wc * ay) * h;
                vx += ax * h;
                vy += ay * h;
                px += vx * h;
                py += vy * h;
                continue;
            }
            double dx = sax + wp * wp * (x - px) + 2.0 * wp * (svx - vx);
            double dy = say + wp * wp * (y - py) + 2.0 * wp * (svy - vy);
            double rx = px - alvoX;
            double ry = py - alvoY;
            double rn = Math.hypot(rx, ry);
            double nx = rn > 1e-6 ? rx / rn : 1.0;
            double ny = rn > 1e-6 ? ry / rn : 0.0;
            double wz = dica ? 1.0 - suave(RAIO_RONDA_Q, RAIO_RONDA_Q * 1.5, rn) : 0.0;
            if (wz > 0.0) {
                double vrad = vx * nx + vy * ny;
                double aradT = dx * nx + dy * ny;
                double aradO = OMEGA_RAIO_RAD_S * OMEGA_RAIO_RAD_S * (RAIO_RONDA_Q - rn) - 2.0 * OMEGA_RAIO_RAD_S * vrad;
                double arad = rn < RAIO_RONDA_Q ? Math.max(aradT, aradO) : (1.0 - wz) * aradT + wz * Math.max(aradT, aradO);
                dx += (arad - aradT) * nx;
                dy += (arad - aradT) * ny;
            }
            double na = Math.hypot(dx, dy);
            if (na > acelMax) {
                dx *= acelMax / na;
                dy *= acelMax / na;
            }
            double ddx = dx - ax;
            double ddy = dy - ay;
            double nd = Math.hypot(ddx, ddy);
            if (nd > trancoPasso) {
                ddx *= trancoPasso / nd;
                ddy *= trancoPasso / nd;
            }
            ax += ddx;
            ay += ddy;
            vx += ax * h;
            vy += ay * h;
            px += vx * h;
            py += vy * h;
        }
    }

    private void passoPolar(float x, float y, float jogX, float jogY, double dtQuadro, double h) {
        if (!polarValido) {
            jcx = jogX;
            jcy = jogY;
            jcvx = 0.0;
            jcvy = 0.0;
        }
        double wj = 2.0 / POLAR_CENTRO_S;
        for (int i = 0; i < SUBPASSOS; i++) {
            jcvx += (wj * wj * (jogX - jcx) - 2.0 * wj * jcvx) * h;
            jcvy += (wj * wj * (jogY - jcy) - 2.0 * wj * jcvy) * h;
            jcx += jcvx * h;
            jcy += jcvy * h;
        }
        double jx = jcx;
        double jy = jcy;
        double sx = x - jx;
        double sy = y - jy;
        double rs = Math.hypot(sx, sy);
        if (!polarValido) {
            double rx = px - jx;
            double ry = py - jy;
            double re = Math.hypot(rx, ry);
            fTh = re > 1e-6 ? Math.atan2(ry, rx) : Math.atan2(sy, sx);
            fRho = inverterAproximar(re);
            double ux = Math.cos(fTh);
            double uy = Math.sin(fTh);
            fOm = (vx * -uy + vy * ux) / Math.max(re, 1.0);
            fVr = (vx * ux + vy * uy) / Math.max(derivadaAproximar(fRho), POLAR_FATOR);
            polarValido = true;
            trocaT = 0.0;
            tx = px;
            ty = py;
            tvx = vx;
            tvy = vy;
            pnx = px;
            pny = py;
        }
        double wt = 2.0 / POLAR_DIRECAO_S;
        double wr = 2.0 / POLAR_RAIO_S;
        double wb = suave(POLAR_SOLTA_ATE_Q, POLAR_FIRME_DESDE_Q, rs);
        double ths = Math.atan2(sy, sx);
        for (int i = 0; i < SUBPASSOS; i++) {
            double e = eixo(ths - fTh) * wb;
            fOm += (wt * wt * e - 2.0 * wt * fOm) * h;
            double rr = aproximar(Math.abs(fRho), POLAR_FATOR);
            double lim = Math.min(POLAR_VEL_TANG_Q_S / Math.max(rr, 1.0), Math.sqrt(POLAR_ACEL_LATERAL_Q_S2 / Math.max(rr, 0.5)));
            fTh += lim * Math.tanh(fOm / lim) * h;
            double ux = Math.cos(fTh);
            double uy = Math.sin(fTh);
            double rt = sx * ux + sy * uy;
            fVr += (wr * wr * (rt - fRho) - 2.0 * wr * fVr) * h;
            double sinal = fRho < 0.0 ? -1.0 : 1.0;
            double fator = 1.0;
            if (fVr * sinal > 0.0) {
                double c = Math.cos(angulo(rumo - Math.atan2(uy * sinal, ux * sinal)));
                double wg = suave(POLAR_ACOPLA_DE_Q, POLAR_ACOPLA_ATE_Q, Math.abs(fRho));
                fator = 1.0 - wg * (1.0 - Math.max(POLAR_SAIDA_VEL_MIN, 0.5 * (1.0 + c)));
            }
            fRho += fVr * fator * h;
        }
        fTh = angulo(fTh);
        double sinal = fRho < 0.0 ? -1.0 : 1.0;
        double rd = sinal * aproximar(Math.abs(fRho), POLAR_FATOR);
        double nx = jx + rd * Math.cos(fTh);
        double ny = jy + rd * Math.sin(fTh);
        if (trocaT < POLAR_TROCA_S) {
            double alvoVx = (nx - pnx) / dtQuadro;
            double alvoVy = (ny - pny) / dtQuadro;
            double frac = trocaT / POLAR_TROCA_S;
            double w = 2.0 / (0.5 * (1.0 - frac) + 0.05);
            for (int i = 0; i < SUBPASSOS; i++) {
                double atx = w * w * (nx - tx) + 2.0 * w * (alvoVx - tvx);
                double aty = w * w * (ny - ty) + 2.0 * w * (alvoVy - tvy);
                tvx += atx * h;
                tvy += aty * h;
                tx += tvx * h;
                ty += tvy * h;
            }
            double b = suave(0.7, 1.0, frac);
            pnx = nx;
            pny = ny;
            nx = (1.0 - b) * tx + b * nx;
            ny = (1.0 - b) * ty + b * ny;
            trocaT += dtQuadro;
        } else {
            pnx = nx;
            pny = ny;
        }
        double nvx = (nx - px) / dtQuadro;
        double nvy = (ny - py) / dtQuadro;
        ax = (nvx - vx) / dtQuadro;
        ay = (nvy - vy) / dtQuadro;
        vx = nvx;
        vy = nvy;
        px = nx;
        py = ny;
        saidaPolar = suave(POLAR_SAIDA_DE_Q_S, POLAR_SAIDA_ATE_Q_S, fVr * sinal);
    }

    private void nariz(boolean dica, double h) {
        double dxa = alvoX - px;
        double dya = alvoY - py;
        double dist = Math.hypot(dxa, dya);
        double vel = Math.hypot(vx, vy);
        double umx = vel > 0.5 ? vx / vel : Math.cos(rumo);
        double umy = vel > 0.5 ? vy / vel : Math.sin(rumo);
        double uax = dist > 1e-6 ? dxa / dist : umx;
        double uay = dist > 1e-6 ? dya / dist : umy;
        peso = dica ? (1.0 - suave(MIRA_ATE_Q, SEGUE_DESDE_Q, dist)) * (1.0 - saidaPolar) : 0.0;
        boolean polar = perfil == PERFIL_F;
        double entra = polar ? POLAR_SEGURA_ENTRA_Q : SEGURA_ENTRA_Q;
        double sai = polar ? POLAR_SEGURA_SAI_Q : SEGURA_SAI_Q;
        if ((macio() || polar) && dist < entra) {
            segurando = true;
        } else if (!(macio() || polar) || dist > sai) {
            segurando = false;
        }
        double desx = segurando ? Math.cos(rumo) : peso * uax + (1.0 - peso) * umx;
        double desy = segurando ? Math.sin(rumo) : peso * uay + (1.0 - peso) * umy;
        double alvoRumo = Math.hypot(desx, desy) > 1e-3 ? Math.atan2(desy, desx) : rumo;
        double taxaMira = (dxa * -vy - dya * -vx) / Math.max(dist * dist, 1.0);
        double ff = segurando ? 0.0 : peso * taxaMira;
        double erro = angulo(alvoRumo - rumo);
        double limGiro = acelGiro * h;
        for (int i = 0; i < SUBPASSOS; i++) {
            double desejado = Math.min(Math.max(ff + ganhoGiro * erro, -giroMax), giroMax);
            giro += Math.min(Math.max(desejado - giro, -limGiro), limGiro);
            rumo += giro * h;
            erro -= giro * h;
        }
        rumo = angulo(rumo);
    }

    static double aproximar(double r, double k) {
        double a = PERTO_ATE_Q;
        double w = LONGE_DESDE_Q - PERTO_ATE_Q;
        if (r <= a) {
            return k * r;
        }
        if (r >= LONGE_DESDE_Q) {
            return r - (1.0 - k) * (a + 0.5 * w);
        }
        double u = (r - a) / w;
        return k * r + (1.0 - k) * w * (u * u * u - 0.5 * u * u * u * u);
    }

    static double derivadaAproximar(double r) {
        double rr = Math.abs(r);
        if (rr <= PERTO_ATE_Q) {
            return POLAR_FATOR;
        }
        if (rr >= LONGE_DESDE_Q) {
            return 1.0;
        }
        double u = (rr - PERTO_ATE_Q) / (LONGE_DESDE_Q - PERTO_ATE_Q);
        return POLAR_FATOR + (1.0 - POLAR_FATOR) * u * u * (3.0 - 2.0 * u);
    }

    static double inverterAproximar(double alvo) {
        double lo = 0.0;
        double hi = alvo / POLAR_FATOR + 60.0;
        for (int i = 0; i < 40; i++) {
            double m = 0.5 * (lo + hi);
            if (aproximar(m, POLAR_FATOR) < alvo) {
                lo = m;
            } else {
                hi = m;
            }
        }
        return 0.5 * (lo + hi);
    }

    private static double eixo(double a) {
        double r = angulo(a);
        if (r > 0.5 * Math.PI) {
            r -= Math.PI;
        } else if (r < -0.5 * Math.PI) {
            r += Math.PI;
        }
        return r;
    }

    private static double suave(double a, double b, double v) {
        double u = Math.min(Math.max((v - a) / (b - a), 0.0), 1.0);
        return u * u * (3.0 - 2.0 * u);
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
