package com.simbaproduz.shadow.helicoptero;

public final class Interpolador {
    public static final int CAPACIDADE = 8;
    public static final double ATRASO_MIN_S = 0.05;
    public static final double ATRASO_MAX_S = 0.50;
    public static final double ATRASO_INICIAL_S = 0.15;
    public static final double ATRASO_TAXA_S_POR_S = 0.05;
    public static final double INTERVALO_INICIAL_S = 0.10;
    public static final double INTERVALO_MAX_VALIDO_S = 0.50;
    public static final double EXTRAPOLACAO_MAX_S = 0.60;
    public static final double VELOCIDADE_SALTO_TILES_S = 600.0;
    public static final double OMEGA_POSICAO_RAD_S = 14.0;
    public static final double VELOCIDADE_MIN_RUMO_TILES_S = 3.0;
    public static final double TAU_VELOCIDADE_RUMO_S = 1.5;
    public static final double TAU_RUMO_S = 0.8;
    public static final double RUMO_MAX_RAD_S = 0.45;
    public static final double ARFAGEM_MAX_RAD = 0.21;
    public static final double ALTURA_TAXA_M_S = 10.0;
    public static final double ENTRADA_S = 1.5;
    public static final double SAIDA_S = 1.5;
    public static final double SILENCIO_INICIO_S = 1.0;
    public static final double PASSO_MAX_S = 0.25;

    public static final class Saida {
        public boolean visivel;
        public float x;
        public float y;
        public float vx;
        public float vy;
        public float velocidade;
        public float rumo;
        public float arfagem;
        public float altura;
        public float alfa;
    }

    private final double[] tempo = new double[CAPACIDADE];
    private final float[] px = new float[CAPACIDADE];
    private final float[] py = new float[CAPACIDADE];
    private int quantidade;
    private int cabeca;
    private boolean ativoAnterior;
    private double alfaEstado;
    private double intervalo = INTERVALO_INICIAL_S;
    private double atraso = ATRASO_INICIAL_S;
    private double trAnterior = Double.NEGATIVE_INFINITY;
    private boolean seguidorValido;
    private double sx;
    private double sy;
    private double svx;
    private double svy;
    private boolean rumoValido;
    private double rumo;
    private double mvx;
    private double mvy;
    private boolean avaliouAntes;
    private double tAvaliacao;
    private boolean alturaValida;
    private double altura;
    private float alturaAlvo = Contrato.ALTURA_PADRAO_M;
    private double tx;
    private double ty;
    private double tvx;
    private double tvy;

    public void alimentar(double agora, boolean ativo, float x, float y, float alturaM) {
        if (!ativo) {
            ativoAnterior = false;
            return;
        }
        boolean novo = !ativoAnterior;
        if (!novo && quantidade > 0) {
            int u = indice(quantidade - 1);
            double dx = x - px[u];
            double dy = y - py[u];
            double dt = Math.max(agora - tempo[u], 1e-3);
            if (Math.sqrt(dx * dx + dy * dy) / dt > VELOCIDADE_SALTO_TILES_S) {
                novo = true;
            }
        }
        if (novo) {
            reiniciar(agora);
        }
        ativoAnterior = true;
        alturaAlvo = alturaM == alturaM ? Math.min(Math.max(alturaM, Contrato.ALTURA_MIN_M), Contrato.ALTURA_MAX_M)
                : Contrato.ALTURA_PADRAO_M;
        if (quantidade == 0) {
            empurrar(agora, x, y);
            return;
        }
        int u = indice(quantidade - 1);
        if (x == px[u] && y == py[u]) {
            return;
        }
        double dtk = agora - tempo[u];
        if (dtk < 1e-4) {
            px[u] = x;
            py[u] = y;
            return;
        }
        if (dtk <= INTERVALO_MAX_VALIDO_S) {
            intervalo += 0.2 * (dtk - intervalo);
        }
        empurrar(agora, x, y);
    }

    public void avaliar(double agora, Saida saida) {
        saida.visivel = false;
        if (quantidade == 0) {
            return;
        }
        double dtAval = avaliouAntes ? Math.max(0.0, agora - tAvaliacao) : 0.0;
        tAvaliacao = agora;
        avaliouAntes = true;
        double silencio = agora - tempo[indice(quantidade - 1)];
        double alvoAlfa = ativoAnterior && silencio <= SILENCIO_INICIO_S ? 1.0 : 0.0;
        double dtAlfa = Math.min(dtAval, PASSO_MAX_S);
        alfaEstado += Math.min(Math.max(alvoAlfa - alfaEstado, -dtAlfa / SAIDA_S), dtAlfa / ENTRADA_S);
        if (alfaEstado <= 0.0 && alvoAlfa == 0.0) {
            return;
        }
        double alvoAtraso = Math.min(Math.max(1.5 * intervalo, ATRASO_MIN_S), ATRASO_MAX_S);
        double passoAtraso = ATRASO_TAXA_S_POR_S * dtAval;
        atraso += Math.min(Math.max(alvoAtraso - atraso, -passoAtraso), passoAtraso);
        double tr = Math.max(agora - atraso, trAnterior);
        trAnterior = tr;
        amostrarCaminho(tr);
        seguir(dtAval);
        atualizarRumo(dtAval);
        atualizarAltura(dtAval);
        double vel = Math.sqrt(svx * svx + svy * svy);
        saida.visivel = true;
        saida.x = (float) sx;
        saida.y = (float) sy;
        saida.vx = (float) svx;
        saida.vy = (float) svy;
        saida.velocidade = (float) vel;
        saida.rumo = (float) rumo;
        saida.arfagem = (float) (Math.min(vel / Contrato.VELOCIDADE_CHEGADA_TILES_S, 1.0) * ARFAGEM_MAX_RAD);
        saida.altura = (float) altura;
        saida.alfa = (float) suave(alfaEstado);
    }

    public double atrasoAtual() {
        return atraso;
    }

    public double intervaloEstimado() {
        return intervalo;
    }

    public int pacotes() {
        return quantidade;
    }

    private void reiniciar(double agora) {
        quantidade = 0;
        cabeca = 0;
        seguidorValido = false;
        rumoValido = false;
        alturaValida = false;
        alfaEstado = 0.0;
        avaliouAntes = false;
        intervalo = INTERVALO_INICIAL_S;
        atraso = ATRASO_INICIAL_S;
        trAnterior = Double.NEGATIVE_INFINITY;
    }

    private void empurrar(double agora, float x, float y) {
        tempo[cabeca] = agora;
        px[cabeca] = x;
        py[cabeca] = y;
        cabeca = (cabeca + 1) % CAPACIDADE;
        if (quantidade < CAPACIDADE) {
            quantidade++;
        }
    }

    private int indice(int i) {
        return (cabeca - quantidade + i + 2 * CAPACIDADE) % CAPACIDADE;
    }

    private void velocidadeJanela(int segmento) {
        int n = quantidade;
        int lo = Math.max(0, segmento - 1);
        int hi = Math.min(n - 1, segmento + 2);
        int a = indice(lo);
        int b = indice(hi);
        double dt = tempo[b] - tempo[a];
        if (dt < 1e-6) {
            tvx = 0.0;
            tvy = 0.0;
            return;
        }
        tvx = (px[b] - px[a]) / dt;
        tvy = (py[b] - py[a]) / dt;
    }

    private void amostrarCaminho(double tr) {
        int n = quantidade;
        int primeiro = indice(0);
        if (n == 1) {
            tx = px[primeiro];
            ty = py[primeiro];
            tvx = 0.0;
            tvy = 0.0;
            return;
        }
        int ultimo = indice(n - 1);
        if (tr <= tempo[primeiro]) {
            tx = px[primeiro];
            ty = py[primeiro];
            velocidadeJanela(0);
            return;
        }
        if (tr >= tempo[ultimo]) {
            velocidadeJanela(n - 2);
            double sobra = tr - tempo[ultimo];
            double extra = Math.min(sobra, EXTRAPOLACAO_MAX_S);
            tx = px[ultimo] + tvx * extra;
            ty = py[ultimo] + tvy * extra;
            if (sobra > EXTRAPOLACAO_MAX_S) {
                tvx = 0.0;
                tvy = 0.0;
            }
            return;
        }
        int seg = 0;
        while (seg < n - 2 && tempo[indice(seg + 1)] <= tr) {
            seg++;
        }
        int a = indice(seg);
        int b = indice(seg + 1);
        double f = (tr - tempo[a]) / (tempo[b] - tempo[a]);
        tx = px[a] + (px[b] - px[a]) * f;
        ty = py[a] + (py[b] - py[a]) * f;
        velocidadeJanela(seg);
    }

    private void seguir(double dtAval) {
        if (!seguidorValido) {
            sx = tx;
            sy = ty;
            svx = tvx;
            svy = tvy;
            seguidorValido = true;
            return;
        }
        if (dtAval <= 0.0) {
            return;
        }
        double dt = Math.min(dtAval, PASSO_MAX_S);
        double e = Math.exp(-OMEGA_POSICAO_RAD_S * dt);
        double cx = sx - (tx - tvx * dt);
        double cy = sy - (ty - tvy * dt);
        double cvx = svx - tvx;
        double cvy = svy - tvy;
        double bx = cvx + OMEGA_POSICAO_RAD_S * cx;
        double by = cvy + OMEGA_POSICAO_RAD_S * cy;
        sx = tx + (cx + bx * dt) * e;
        sy = ty + (cy + by * dt) * e;
        svx = tvx + (cvx - OMEGA_POSICAO_RAD_S * bx * dt) * e;
        svy = tvy + (cvy - OMEGA_POSICAO_RAD_S * by * dt) * e;
    }

    private void atualizarRumo(double dtAval) {
        if (!rumoValido) {
            mvx = svx;
            mvy = svy;
        } else if (dtAval > 0.0) {
            double k = 1.0 - Math.exp(-Math.min(dtAval, PASSO_MAX_S) / TAU_VELOCIDADE_RUMO_S);
            mvx += (svx - mvx) * k;
            mvy += (svy - mvy) * k;
        }
        double vel = Math.sqrt(mvx * mvx + mvy * mvy);
        if (vel <= VELOCIDADE_MIN_RUMO_TILES_S) {
            return;
        }
        double alvo = Math.atan2(mvy, mvx);
        if (!rumoValido) {
            rumo = alvo;
            rumoValido = true;
            return;
        }
        if (dtAval <= 0.0) {
            return;
        }
        double dt = Math.min(dtAval, PASSO_MAX_S);
        double d = angulo(alvo - rumo);
        double passo = d * (1.0 - Math.exp(-dt / TAU_RUMO_S));
        double lim = RUMO_MAX_RAD_S * dt;
        passo = Math.min(Math.max(passo, -lim), lim);
        rumo = angulo(rumo + passo);
    }

    private void atualizarAltura(double dtAval) {
        if (!alturaValida) {
            altura = alturaAlvo;
            alturaValida = true;
            return;
        }
        double lim = ALTURA_TAXA_M_S * Math.min(dtAval, PASSO_MAX_S);
        altura += Math.min(Math.max(alturaAlvo - altura, -lim), lim);
    }

    private static double angulo(double a) {
        double r = a;
        while (r > Math.PI) {
            r -= 2.0 * Math.PI;
        }
        while (r < -Math.PI) {
            r += 2.0 * Math.PI;
        }
        return r;
    }

    private static double suave(double f) {
        double t = Math.min(Math.max(f, 0.0), 1.0);
        return t * t * (3.0 - 2.0 * t);
    }
}
