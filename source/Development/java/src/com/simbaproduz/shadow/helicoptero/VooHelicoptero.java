package com.simbaproduz.shadow.helicoptero;

public final class VooHelicoptero {

    public enum Modo {
        PROPRIO,
        PERSEGUIR
    }

    public static final int FASE_INATIVO = 0;
    public static final int FASE_CHEGADA = 1;
    public static final int FASE_PATRULHA = 2;
    public static final int FASE_ACOMPANHAR = 3;
    public static final int FASE_SEGUIR = 4;
    public static final int FASE_SAIDA = 5;
    public static final int FASE_PERSEGUIR = 6;

    public static final int MANOBRA_CRUZAR = 0;
    public static final int MANOBRA_AFASTAR = 1;
    public static final int MANOBRA_VOLTAR = 2;
    public static final int MANOBRA_ORBITA = 3;

    public static final double G_Q_S2 = 9.81;
    public static final double ESCALA_FROUDE = 0.133;
    public static final double PASSO_S = 1.0 / 120.0;
    public static final int PASSOS_MAX_POR_QUADRO = 60;
    public static final double V_MAX_Q_S = 25.0;
    public static final double V_PASSAGEM_Q_S = 15.0;
    public static final double V_CURVA_Q_S = 9.0;
    public static final double V_ORBITA_Q_S = 10.0;
    public static final double R_ORBITA_Q = 13.0;
    public static final double VOLTAS_ORBITA = 2.0;
    public static final int PASSAGENS_POR_CICLO = 2;
    public static final double L_AFASTAR_Q = 22.0;
    public static final double INCLINACAO_MAX_RAD = 0.7853981633974483;
    public static final double V_MIN_CURVA_Q_S = 3.0;
    public static final double GIRO_PEDAL_MAX_RAD_S = 0.9;
    public static final double GIRO_PAIRADO_RAD_S = 0.4;
    public static final double TAU_INCLINACAO_S = 0.35;
    public static final double GANHO_RUMO_1_S = 1.8;
    public static final double ACEL_MAX_Q_S2 = 2.6;
    public static final double FREIO_MAX_Q_S2 = 3.6;
    public static final double TAU_VELOCIDADE_S = 0.8;
    public static final double TAU_ACEL_S = 0.3;
    public static final double GANHO_ORBITA = 1.5;
    public static final double ANTECIPA_S = 0.8;
    public static final double ANTECIPA_ALVO_S = 1.0;
    public static final double GANHO_DISTANCIA_1_S = 0.6;
    public static final double V_ALVO_ANDANDO_Q_S = 6.0;
    public static final double V_ALVO_PAROU_Q_S = 4.0;
    public static final double V_PONTO_LENTO_Q_S = 4.0;
    public static final double T_ACOMPANHAR_S = 1.0;
    public static final double T_PATRULHAR_S = 2.0;
    public static final double T_LENTO_S = 0.5;
    public static final double R_SAIDA_Q = 120.0;
    public static final double R_SAIDA_TEMPO_Q = 80.0;
    public static final double CAIXA_PAIRAR_Q = 60.0;
    public static final double AFAST_MAX_Q = 140.0;
    public static final double COLEIRA_CENTRO_Q = 72.0;
    public static final double TEMPO_EVENTO_S = 60.0;
    public static final double T_SAIDA_CAIXA_S = 0.3;
    public static final double TAU_CENTRO_LENTO_S = 2.0;
    public static final double R_VOLTA_Q = 100.0;
    public static final double MARGEM_VOLTA_Q = 15.0;
    public static final double T_SAIDA_S = 1.0;
    public static final double CAIXA_DICA_Q = 110.0;
    public static final double T_DICA_FORA_S = 3.0;
    public static final double R_CHEGOU_Q = 8.0;
    public static final double TAU_CENTRO_DICA_S = 0.5;
    public static final double TAU_CENTRO_ESTIMADO_S = 1.5;
    public static final double TAU_VEL_CENTRO_S = 0.5;
    public static final double TAU_VEL_DICA_S = 0.5;
    public static final double SALTO_DICA_Q_S = 60.0;
    public static final double PESO_CANTO = 0.2;
    public static final double ANGULO_CANTO_RAD = 0.4363323129985824;
    public static final double PASSO_MIN_CANTO_Q = 0.05;
    public static final double V_CHEGADA_MIN_Q_S = 19.0;
    public static final double V_PAIRAR_MAX_Q_S = 17.0;
    public static final double EXTRAPOLA_MAX_S = 0.6;
    public static final double TAU_DECAI_GUIA_S = 0.5;
    public static final double TAU_VEL_GUIA_S = 0.25;
    public static final double SALTO_Q_S = 600.0;
    public static final double SALTO_MIN_Q = 2.0;
    public static final double ENTRADA_S = 1.5;
    public static final double SAIDA_S = 1.5;
    public static final double SILENCIO_PROPRIO_S = 4.0;
    public static final double SILENCIO_PERSEGUIR_S = 1.5;
    public static final double INICIO_SEM_MOVIMENTO_S = 0.5;
    public static final double ARFAGEM_POR_Q_S = 0.006;
    public static final double ARFAGEM_MAX_RAD = 0.21;
    public static final double PASSOU_RAIO_Q = 4.0;
    public static final double R_PAIRAR_Q = 2.5;
    public static final double PASSOU_JANELA_Q = 12.0;
    public static final double VOLTAR_LIBERA_RAD = 1.7453292519943295;

    private static final double DOIS_PI = Math.PI * 2.0;
    private static final double F_INCLINACAO = 1.0 - Math.exp(-PASSO_S / TAU_INCLINACAO_S);
    private static final double F_ACEL = 1.0 - Math.exp(-PASSO_S / TAU_ACEL_S);
    private static final double F_CENTRO_DICA = 1.0 - Math.exp(-PASSO_S / TAU_CENTRO_DICA_S);
    private static final double F_CENTRO_ESTIMADO = 1.0 - Math.exp(-PASSO_S / TAU_CENTRO_ESTIMADO_S);
    private static final double F_VEL_CENTRO = 1.0 - Math.exp(-PASSO_S / TAU_VEL_CENTRO_S);
    private static final double TAN_INCLINACAO_MAX = Math.tan(INCLINACAO_MAX_RAD);
    private static final double F_CENTRO_LENTO = 1.0 - Math.exp(-PASSO_S / TAU_CENTRO_LENTO_S);

    public static final class Saida {
        public boolean visivel;
        public float x;
        public float y;
        public float rumo;
        public float velocidade;
        public float inclinacao;
        public float arfagem;
        public float alfa;
        public int fase;
        public int manobra;
        public float centroX;
        public float centroY;
    }

    private final Modo modo;

    private boolean relogioIniciado;
    private double tSim;
    private boolean ativoAnterior;
    private int fase = FASE_INATIVO;
    private int manobra = MANOBRA_CRUZAR;

    private int amostras;
    private double zx;
    private double zy;
    private double tz;
    private double tInicioEvento;
    private double gvx;
    private double gvy;
    private boolean temPassoAnterior;
    private double pdx;
    private double pdy;
    private double vMaxVista;
    private int cantos;
    private double tUltimoCanto;
    private boolean cEstValido;
    private double cEstX;
    private double cEstY;

    private boolean dicaValida;
    private double dicaX;
    private double dicaY;
    private boolean dicaAnteriorValida;
    private double dicaAntX;
    private double dicaAntY;
    private double tDicaAnt;
    private double hvx;
    private double hvy;
    private boolean usandoDica;
    private double tDicaFora;

    private double cx;
    private double cy;
    private double cvx;
    private double cvy;

    private boolean inicializado;
    private double x;
    private double y;
    private double rumo;
    private double v;
    private double giro;
    private double aFiltrada;
    private double x0;
    private double y0;
    private double rumo0;
    private double v0;
    private double giro0;
    private double aFiltrada0;
    private double alfa0;
    private double tChegada = Double.NaN;
    private boolean saindoPorTempo;

    private double alfa;
    private double tLento;
    private double tAndando;
    private double tParado;
    private double tLonge;
    private double tPerto;
    private double tPairando;
    private int sentidoOrbita = 1;
    private boolean orbitaLivre;
    private int passagens;
    private double varrido;
    private double thetaAnterior;
    private double rumoFixo;
    private boolean forcandoVolta;

    private double gpx;
    private double gpy;
    private double gvex;
    private double gvey;

    public VooHelicoptero(Modo modo) {
        this.modo = modo;
    }

    public Modo modo() {
        return modo;
    }

    public void atualizar(double agora, boolean ativo, float xJogo, float yJogo, float xDica, float yDica, Saida saida) {
        if (!relogioIniciado || agora < tSim - 1.0) {
            relogioIniciado = true;
            tSim = agora;
        }
        boolean dica = Float.isFinite(xDica) && Float.isFinite(yDica);
        receberDica(agora, dica, xDica, yDica);
        if (ativo && Float.isFinite(xJogo) && Float.isFinite(yJogo)) {
            boolean novo = !ativoAnterior || fase == FASE_INATIVO;
            if (!novo && amostras > 0) {
                double dt = Math.max(agora - tz, 1e-3);
                double dd = Math.hypot(xJogo - zx, yJogo - zy);
                if (dd > SALTO_MIN_Q && dd / dt > SALTO_Q_S) {
                    novo = true;
                }
            }
            if (novo) {
                reiniciarEvento(agora, xJogo, yJogo);
            } else if (xJogo != (float) zx || yJogo != (float) zy) {
                receberAmostra(agora, xJogo, yJogo);
            }
            ativoAnterior = true;
        } else {
            if (ativoAnterior && fase != FASE_INATIVO && fase != FASE_SAIDA) {
                fase = FASE_SAIDA;
            }
            ativoAnterior = false;
        }
        avancar(agora);
        preencher(agora, saida);
    }

    private void receberDica(double agora, boolean valida, float xd, float yd) {
        dicaValida = valida;
        if (!valida) {
            dicaAnteriorValida = false;
            hvx = 0.0;
            hvy = 0.0;
            return;
        }
        dicaX = xd;
        dicaY = yd;
        if (dicaAnteriorValida) {
            double dt = agora - tDicaAnt;
            if (dt > 1e-4) {
                double vx = (dicaX - dicaAntX) / dt;
                double vy = (dicaY - dicaAntY) / dt;
                if (Math.hypot(vx, vy) > SALTO_DICA_Q_S) {
                    hvx = 0.0;
                    hvy = 0.0;
                } else {
                    double f = 1.0 - Math.exp(-dt / TAU_VEL_DICA_S);
                    hvx += f * (vx - hvx);
                    hvy += f * (vy - hvy);
                }
            }
        }
        dicaAnteriorValida = true;
        dicaAntX = dicaX;
        dicaAntY = dicaY;
        tDicaAnt = agora;
    }

    private void reiniciarEvento(double agora, float xJogo, float yJogo) {
        amostras = 1;
        zx = xJogo;
        zy = yJogo;
        tz = agora;
        tInicioEvento = agora;
        gvx = 0.0;
        gvy = 0.0;
        temPassoAnterior = false;
        vMaxVista = 0.0;
        cantos = 0;
        tUltimoCanto = agora;
        cEstValido = false;
        usandoDica = false;
        tDicaFora = 0.0;
        cx = xJogo;
        cy = yJogo;
        cvx = 0.0;
        cvy = 0.0;
        inicializado = false;
        x = xJogo;
        y = yJogo;
        rumo = 0.0;
        v = 0.0;
        giro = 0.0;
        aFiltrada = 0.0;
        guardarAnterior();
        alfa = 0.0;
        alfa0 = 0.0;
        tChegada = Double.NaN;
        saindoPorTempo = false;
        tLento = 0.0;
        tAndando = 0.0;
        tParado = 0.0;
        tLonge = 0.0;
        tPerto = 0.0;
        tPairando = 0.0;
        orbitaLivre = false;
        passagens = 0;
        varrido = 0.0;
        forcandoVolta = false;
        manobra = MANOBRA_CRUZAR;
        fase = modo == Modo.PERSEGUIR ? FASE_PERSEGUIR : FASE_CHEGADA;
        if (modo == Modo.PROPRIO && dicaValida && dentroDaCaixa(xJogo, yJogo)) {
            usandoDica = true;
            cx = dicaX;
            cy = dicaY;
            fase = FASE_PATRULHA;
        }
        tSim = agora;
    }

    private void receberAmostra(double agora, float xJogo, float yJogo) {
        double dt = agora - tz;
        double sx = xJogo - zx;
        double sy = yJogo - zy;
        if (dt > 1e-6) {
            double vx = sx / dt;
            double vy = sy / dt;
            if (amostras == 1) {
                gvx = vx;
                gvy = vy;
            } else {
                double f = 1.0 - Math.exp(-dt / TAU_VEL_GUIA_S);
                gvx += f * (vx - gvx);
                gvy += f * (vy - gvy);
            }
            if (amostras >= 3) {
                double vg = Math.hypot(gvx, gvy);
                if (vg > vMaxVista) {
                    vMaxVista = vg;
                }
            }
        }
        double passo = Math.hypot(sx, sy);
        if (passo >= PASSO_MIN_CANTO_Q) {
            if (temPassoAnterior) {
                double cruz = pdx * sy - pdy * sx;
                double esc = pdx * sx + pdy * sy;
                if (Math.abs(Math.atan2(cruz, esc)) > ANGULO_CANTO_RAD) {
                    registrarCanto(agora, zx, zy);
                }
            }
            pdx = sx;
            pdy = sy;
            temPassoAnterior = true;
        }
        zx = xJogo;
        zy = yJogo;
        tz = agora;
        amostras++;
    }

    private void registrarCanto(double agora, double px, double py) {
        if (!cEstValido) {
            cEstX = px;
            cEstY = py;
            cEstValido = true;
        } else {
            cEstX += PESO_CANTO * (px - cEstX);
            cEstY += PESO_CANTO * (py - cEstY);
        }
        cantos++;
        tUltimoCanto = agora;
    }

    private boolean dentroDaCaixa(double px, double py) {
        return Math.max(Math.abs(px - dicaX), Math.abs(py - dicaY)) <= CAIXA_DICA_Q;
    }

    private void guardarAnterior() {
        x0 = x;
        y0 = y;
        rumo0 = rumo;
        v0 = v;
        giro0 = giro;
        aFiltrada0 = aFiltrada;
        alfa0 = alfa;
    }

    private void avancar(double agora) {
        if (agora - tSim > PASSOS_MAX_POR_QUADRO * PASSO_S) {
            tSim = agora - PASSOS_MAX_POR_QUADRO * PASSO_S;
        }
        while (tSim < agora) {
            guardarAnterior();
            passo(tSim + PASSO_S);
            tSim += PASSO_S;
        }
    }

    private void passo(double t) {
        if (fase == FASE_INATIVO) {
            return;
        }
        guia(t);
        if (!inicializado) {
            tentarIniciar(t);
            if (!inicializado) {
                return;
            }
        }
        atualizarCentro(t);
        decidirFase();
        double rumoDesejado;
        double vDesejada;
        boolean forcarDireita = false;
        switch (fase) {
            case FASE_PATRULHA -> {
                patrulhar();
                rumoDesejado = cmdRumo;
                vDesejada = cmdV;
                forcarDireita = cmdForcar;
            }
            case FASE_ACOMPANHAR -> {
                acompanhar();
                rumoDesejado = cmdRumo;
                vDesejada = cmdV;
            }
            case FASE_SAIDA -> {
                rumoDesejado = rumo;
                vDesejada = Math.max(v, V_PASSAGEM_Q_S);
            }
            default -> {
                perseguir();
                rumoDesejado = cmdRumo;
                vDesejada = cmdV;
            }
        }
        integrar(rumoDesejado, vDesejada, forcarDireita);
        atualizarAlfa(t);
    }

    private double cmdRumo;
    private double cmdV;
    private boolean cmdForcar;

    private void guia(double t) {
        double desde = t - tz;
        double ext = Math.max(0.0, Math.min(desde, EXTRAPOLA_MAX_S));
        double decai = desde > EXTRAPOLA_MAX_S ? Math.exp(-(desde - EXTRAPOLA_MAX_S) / TAU_DECAI_GUIA_S) : 1.0;
        gpx = zx + gvx * ext;
        gpy = zy + gvy * ext;
        gvex = gvx * decai;
        gvey = gvy * decai;
    }

    private void tentarIniciar(double t) {
        double vg = Math.hypot(gvx, gvy);
        if (amostras >= 2 && vg > 0.5) {
            rumo = Math.atan2(gvy, gvx);
            v = Math.min(vg, V_MAX_Q_S);
        } else if (t - tInicioEvento >= INICIO_SEM_MOVIMENTO_S) {
            double bx = cx - gpx;
            double by = cy - gpy;
            rumo = Math.hypot(bx, by) > 1.0 ? Math.atan2(by, bx) : 0.0;
            v = 0.0;
        } else {
            return;
        }
        x = gpx;
        y = gpy;
        giro = 0.0;
        aFiltrada = 0.0;
        inicializado = true;
        guardarAnterior();
    }

    private void atualizarCentro(double t) {
        if (modo == Modo.PROPRIO && dicaValida) {
            if (dentroDaCaixa(gpx, gpy)) {
                tDicaFora = 0.0;
                if (!usandoDica && fase != FASE_CHEGADA) {
                    usandoDica = true;
                }
            } else {
                tDicaFora += PASSO_S;
                if (tDicaFora > T_DICA_FORA_S) {
                    usandoDica = false;
                }
            }
        } else {
            usandoDica = false;
        }
        double alvoX;
        double alvoY;
        double f;
        if (usandoDica) {
            alvoX = dicaX;
            alvoY = dicaY;
            double ex = dicaX - gpx;
            double ey = dicaY - gpy;
            double e = Math.hypot(ex, ey);
            if (e > COLEIRA_CENTRO_Q) {
                alvoX = gpx + ex * (COLEIRA_CENTRO_Q / e);
                alvoY = gpy + ey * (COLEIRA_CENTRO_Q / e);
            }
            f = F_CENTRO_DICA;
        } else if (cEstValido && modo == Modo.PROPRIO) {
            if (Math.hypot(gvex, gvey) < V_PONTO_LENTO_Q_S) {
                cEstX += F_CENTRO_LENTO * (gpx - cEstX);
                cEstY += F_CENTRO_LENTO * (gpy - cEstY);
            }
            alvoX = cEstX;
            alvoY = cEstY;
            f = F_CENTRO_ESTIMADO;
        } else {
            alvoX = gpx;
            alvoY = gpy;
            f = F_CENTRO_ESTIMADO;
        }
        double ncx = cx + f * (alvoX - cx);
        double ncy = cy + f * (alvoY - cy);
        cvx += F_VEL_CENTRO * ((ncx - cx) / PASSO_S - cvx);
        cvy += F_VEL_CENTRO * ((ncy - cy) / PASSO_S - cvy);
        cx = ncx;
        cy = ncy;
    }

    private void decidirFase() {
        if (fase == FASE_SAIDA || fase == FASE_PERSEGUIR) {
            return;
        }
        double dGuia = Math.hypot(gpx - cx, gpy - cy);
        if (fase == FASE_CHEGADA) {
            boolean chegou = false;
            if (dicaValida && dentroDaCaixa(gpx, gpy)) {
                double dDica = Math.hypot(gpx - dicaX, gpy - dicaY);
                if (dDica < R_CHEGOU_Q || cantos >= 1) {
                    chegou = true;
                    usandoDica = true;
                    tDicaFora = 0.0;
                }
            } else {
                double vg = Math.hypot(gvex, gvey);
                if (vMaxVista >= V_CHEGADA_MIN_Q_S && vg <= V_PAIRAR_MAX_Q_S) {
                    tPairando += PASSO_S;
                } else {
                    tPairando = 0.0;
                }
                tLento = vg < V_PONTO_LENTO_Q_S ? tLento + PASSO_S : 0.0;
                if (vMaxVista >= V_CHEGADA_MIN_Q_S && cantos >= 1) {
                    chegou = true;
                } else if (cantos >= 2) {
                    chegou = true;
                } else if (tLento > T_LENTO_S) {
                    if (!cEstValido) {
                        cEstX = gpx;
                        cEstY = gpy;
                        cEstValido = true;
                    }
                    chegou = true;
                } else if (tPairando > 0.3) {
                    if (!cEstValido) {
                        cEstX = gpx;
                        cEstY = gpy;
                        cEstValido = true;
                    }
                    chegou = true;
                }
            }
            if (chegou) {
                fase = FASE_PATRULHA;
                manobra = MANOBRA_CRUZAR;
                passagens = 0;
                tLonge = 0.0;
                tChegada = tSim;
            }
            return;
        }
        boolean depoisDoTempo = !Double.isNaN(tChegada) && tSim - tChegada >= TEMPO_EVENTO_S;
        boolean longe;
        double esperar;
        if (usandoDica) {
            double cheb = Math.max(Math.abs(gpx - dicaX), Math.abs(gpy - dicaY));
            longe = cheb > CAIXA_DICA_Q || (depoisDoTempo && cheb > CAIXA_PAIRAR_Q);
            esperar = T_SAIDA_CAIXA_S;
        } else {
            longe = dGuia > R_SAIDA_Q || (depoisDoTempo && dGuia > R_SAIDA_TEMPO_Q);
            esperar = T_SAIDA_S;
        }
        if (longe) {
            tLonge += PASSO_S;
        } else {
            tLonge = 0.0;
        }
        boolean coleira = fase != FASE_SEGUIR && Math.hypot(x - gpx, y - gpy) > AFAST_MAX_Q;
        if (fase == FASE_SEGUIR) {
            boolean voltou = dicaValida
                    ? Math.max(Math.abs(gpx - dicaX), Math.abs(gpy - dicaY)) < CAIXA_DICA_Q - MARGEM_VOLTA_Q
                    : dGuia < R_VOLTA_Q;
            if (voltou) {
                tPerto += PASSO_S;
            } else {
                tPerto = 0.0;
            }
            if (tPerto > T_SAIDA_S && !saindoPorTempo) {
                fase = FASE_PATRULHA;
                manobra = MANOBRA_CRUZAR;
                passagens = 0;
                tPerto = 0.0;
            }
            return;
        }
        if (tLonge > esperar || coleira) {
            saindoPorTempo = depoisDoTempo && !coleira;
            fase = FASE_SEGUIR;
            tLonge = 0.0;
            tPerto = 0.0;
            return;
        }
        double vAlvo = usandoDica ? Math.hypot(hvx, hvy) : 0.0;
        if (fase == FASE_PATRULHA) {
            tAndando = vAlvo > V_ALVO_ANDANDO_Q_S ? tAndando + PASSO_S : 0.0;
            if (tAndando > T_ACOMPANHAR_S) {
                fase = FASE_ACOMPANHAR;
                tParado = 0.0;
            }
        } else if (fase == FASE_ACOMPANHAR) {
            tParado = vAlvo < V_ALVO_PAROU_Q_S ? tParado + PASSO_S : 0.0;
            if (tParado > T_PATRULHAR_S) {
                fase = FASE_PATRULHA;
                manobra = MANOBRA_CRUZAR;
                passagens = 0;
                tAndando = 0.0;
            }
        }
    }

    private void perseguir() {
        double vg = Math.hypot(gvex, gvey);
        if (fase == FASE_PERSEGUIR) {
            tLento = vg < V_PONTO_LENTO_Q_S ? tLento + PASSO_S : 0.0;
            if (!orbitaLivre && tLento > T_LENTO_S) {
                orbitaLivre = true;
                sentidoOrbita = ladoDoCentro();
            } else if (orbitaLivre && vg > V_PONTO_LENTO_Q_S * 1.5) {
                orbitaLivre = false;
            }
            if (orbitaLivre) {
                orbitar(cx, cy, 0.0, 0.0);
                return;
            }
        }
        double ax = gpx + gvex * ANTECIPA_S;
        double ay = gpy + gvey * ANTECIPA_S;
        cmdRumo = Math.hypot(ax - x, ay - y) < R_PAIRAR_Q ? rumo : Math.atan2(ay - y, ax - x);
        double atras;
        if (vg > 0.5) {
            atras = ((gpx - x) * gvex + (gpy - y) * gvey) / vg;
        } else {
            atras = Math.hypot(gpx - x, gpy - y);
        }
        double vd = vg + GANHO_DISTANCIA_1_S * atras;
        vd = Math.max(vg > V_PONTO_LENTO_Q_S ? 0.5 * vg : 0.0, Math.min(V_MAX_Q_S, vd));
        double erro = Math.abs(angulo(cmdRumo - rumo));
        double teto = V_CURVA_Q_S + (V_MAX_Q_S - V_CURVA_Q_S) * Math.max(0.0, Math.cos(erro));
        cmdV = Math.min(vd, teto);
        cmdForcar = false;
    }

    private int ladoDoCentro() {
        double rx = cx - x;
        double ry = cy - y;
        double cruz = Math.cos(rumo) * ry - Math.sin(rumo) * rx;
        return cruz >= 0.0 ? 1 : -1;
    }

    private void orbitar(double ox, double oy, double ovx, double ovy) {
        double rx = x - ox;
        double ry = y - oy;
        double d = Math.hypot(rx, ry);
        double theta = Math.atan2(ry, rx);
        double campo;
        if (d > R_ORBITA_Q) {
            campo = theta + Math.PI - sentidoOrbita * Math.asin(R_ORBITA_Q / d);
        } else {
            campo = theta + sentidoOrbita * (Math.PI * 0.5 + Math.atan(GANHO_ORBITA * (d - R_ORBITA_Q) / R_ORBITA_Q));
        }
        double vgx = ovx + V_ORBITA_Q_S * Math.cos(campo);
        double vgy = ovy + V_ORBITA_Q_S * Math.sin(campo);
        cmdRumo = Math.atan2(vgy, vgx);
        cmdV = Math.max(V_CURVA_Q_S * 0.6, Math.min(V_MAX_Q_S, Math.hypot(vgx, vgy)));
        cmdForcar = false;
    }

    private void patrulhar() {
        double rx = x - cx;
        double ry = y - cy;
        double d = Math.hypot(rx, ry);
        cmdForcar = false;
        switch (manobra) {
            case MANOBRA_CRUZAR -> {
                double ax = cx + cvx * ANTECIPA_ALVO_S;
                double ay = cy + cvy * ANTECIPA_ALVO_S;
                cmdRumo = Math.atan2(ay - y, ax - x);
                double erro = Math.abs(angulo(cmdRumo - rumo));
                double teto = V_CURVA_Q_S + (V_PASSAGEM_Q_S - V_CURVA_Q_S) * Math.max(0.0, Math.cos(erro));
                cmdV = teto;
                boolean frente = Math.cos(rumo) * (cx - x) + Math.sin(rumo) * (cy - y) > 0.0;
                if (d < PASSOU_RAIO_Q || (d < PASSOU_JANELA_Q && !frente)) {
                    manobra = MANOBRA_AFASTAR;
                    rumoFixo = rumo;
                }
            }
            case MANOBRA_AFASTAR -> {
                cmdRumo = rumoFixo;
                cmdV = V_PASSAGEM_Q_S;
                if (d >= L_AFASTAR_Q) {
                    passagens++;
                    if (passagens >= PASSAGENS_POR_CICLO) {
                        manobra = MANOBRA_ORBITA;
                        sentidoOrbita = 1;
                        varrido = 0.0;
                        thetaAnterior = Math.atan2(ry, rx);
                        passagens = 0;
                    } else {
                        manobra = MANOBRA_VOLTAR;
                        forcandoVolta = true;
                    }
                }
            }
            case MANOBRA_VOLTAR -> {
                cmdRumo = Math.atan2(cy - y, cx - x);
                cmdV = V_CURVA_Q_S;
                if (Math.abs(angulo(cmdRumo - rumo)) < VOLTAR_LIBERA_RAD) {
                    forcandoVolta = false;
                    manobra = MANOBRA_CRUZAR;
                } else {
                    cmdForcar = forcandoVolta;
                }
            }
            default -> {
                double theta = Math.atan2(ry, rx);
                varrido += sentidoOrbita * angulo(theta - thetaAnterior);
                thetaAnterior = theta;
                orbitar(cx, cy, cvx, cvy);
                if (varrido >= VOLTAS_ORBITA * DOIS_PI) {
                    manobra = MANOBRA_CRUZAR;
                }
            }
        }
    }

    private void acompanhar() {
        double ax = cx + cvx * ANTECIPA_ALVO_S * 1.5;
        double ay = cy + cvy * ANTECIPA_ALVO_S * 1.5;
        cmdRumo = Math.atan2(ay - y, ax - x);
        double vAlvo = Math.hypot(cvx, cvy);
        double d = Math.hypot(ax - x, ay - y);
        double vd = vAlvo + GANHO_DISTANCIA_1_S * (d - PASSOU_RAIO_Q);
        double erro = Math.abs(angulo(cmdRumo - rumo));
        double teto = V_CURVA_Q_S + (V_MAX_Q_S - V_CURVA_Q_S) * Math.max(0.0, Math.cos(erro));
        cmdV = Math.max(V_CURVA_Q_S * 0.5, Math.min(Math.min(V_MAX_Q_S, vd), teto));
        cmdForcar = false;
    }

    private void integrar(double rumoDesejado, double vDesejada, boolean forcarDireita) {
        double erro = angulo(rumoDesejado - rumo);
        if (forcarDireita && erro < 0.0) {
            erro += DOIS_PI;
        }
        double vEf = Math.max(v, V_MIN_CURVA_Q_S);
        double pedal = GIRO_PAIRADO_RAD_S + (GIRO_PEDAL_MAX_RAD_S - GIRO_PAIRADO_RAD_S) * Math.min(1.0, v / V_CURVA_Q_S);
        double giroMax = Math.min(G_Q_S2 * TAN_INCLINACAO_MAX / vEf, pedal);
        double comando = Math.max(-giroMax, Math.min(giroMax, GANHO_RUMO_1_S * erro));
        giro += F_INCLINACAO * (comando - giro);
        if (giro > giroMax) {
            giro = giroMax;
        } else if (giro < -giroMax) {
            giro = -giroMax;
        }
        double a = (vDesejada - v) / TAU_VELOCIDADE_S;
        a = Math.max(-FREIO_MAX_Q_S2, Math.min(ACEL_MAX_Q_S2, a));
        v = Math.max(0.0, v + a * PASSO_S);
        aFiltrada += F_ACEL * (a - aFiltrada);
        double meio = rumo + giro * PASSO_S * 0.5;
        x += v * PASSO_S * Math.cos(meio);
        y += v * PASSO_S * Math.sin(meio);
        rumo = angulo(rumo + giro * PASSO_S);
    }

    private void atualizarAlfa(double t) {
        double alvo;
        if (fase == FASE_SAIDA) {
            alvo = 0.0;
        } else {
            double silencio = modo == Modo.PROPRIO ? SILENCIO_PROPRIO_S : SILENCIO_PERSEGUIR_S;
            alvo = t - tz > silencio ? 0.0 : 1.0;
        }
        if (alfa < alvo) {
            alfa = Math.min(alvo, alfa + PASSO_S / ENTRADA_S);
        } else if (alfa > alvo) {
            alfa = Math.max(alvo, alfa - PASSO_S / SAIDA_S);
        }
        if (fase == FASE_SAIDA && alfa <= 0.0) {
            fase = FASE_INATIVO;
            inicializado = false;
        }
    }

    private void preencher(double agora, Saida s) {
        s.fase = fase;
        s.manobra = manobra;
        s.centroX = (float) cx;
        s.centroY = (float) cy;
        if (fase == FASE_INATIVO || !inicializado) {
            s.visivel = false;
            s.alfa = 0f;
            return;
        }
        double f = 1.0 - (tSim - agora) / PASSO_S;
        f = Math.max(0.0, Math.min(1.0, f));
        double px = x0 + (x - x0) * f;
        double py = y0 + (y - y0) * f;
        double pr = angulo(rumo0 + angulo(rumo - rumo0) * f);
        double pv = v0 + (v - v0) * f;
        double pg = giro0 + (giro - giro0) * f;
        double pa = aFiltrada0 + (aFiltrada - aFiltrada0) * f;
        double pal = alfa0 + (alfa - alfa0) * f;
        double a = pal * pal * (3.0 - 2.0 * pal);
        s.visivel = a > 0.0;
        s.x = (float) px;
        s.y = (float) py;
        s.rumo = (float) pr;
        s.velocidade = (float) pv;
        s.inclinacao = (float) Math.atan(pv * pg / G_Q_S2);
        double arf = ARFAGEM_POR_Q_S * pv + Math.atan(pa / G_Q_S2);
        s.arfagem = (float) Math.max(-ARFAGEM_MAX_RAD, Math.min(ARFAGEM_MAX_RAD, arf));
        s.alfa = (float) a;
    }

    private static double angulo(double a) {
        double r = a % DOIS_PI;
        if (r > Math.PI) {
            r -= DOIS_PI;
        } else if (r <= -Math.PI) {
            r += DOIS_PI;
        }
        return r;
    }
}
