package com.simbaproduz.shadow;

import java.nio.FloatBuffer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

final class SMBShadowLuzesEstatico {
    static final int CARTAO_FLOATS = 13;
    static final int VERTICES = 6;
    static final float RECUO_TRONCO = 0.15f;
    static final float RECUO_MAXIMO = 0.5f;
    static final float PX_TILE = 90.50967f;
    static final double MARGEM = 2.0;
    static final double MOVER = 1.5;
    private static final int TRONCO = 0;
    private static final int COPA = 1;
    private static final int OBJETO = 2;
    static final int TETO_TOCHA = 30;
    static final int MARGEM_TETO = 6;

    static final class Teto {
        static final double TRAVA = 2.5;
        double trava = TRAVA;
        private long[] chaves = new long[64];
        private boolean[] dentro = new boolean[64];
        private float[] trocaX = new float[64];
        private float[] trocaY = new float[64];
        private long[] nChaves = new long[64];
        private boolean[] nDentro = new boolean[64];
        private float[] nX = new float[64];
        private float[] nY = new float[64];
        private long[] distancias = new long[256];
        private long[] porChave = new long[256];
        private long[] chaveR = new long[256];
        private boolean[] simR = new boolean[256];
        private float[] xR = new float[256];
        private float[] yR = new float[256];
        private int n;

        void limpar() {
            n = 0;
        }

        int guardadas() {
            return n;
        }

        static long chave(int x, int y, int z, int tipo) {
            return ((long) (x & 0xffff) << 22) | ((long) (y & 0xffff) << 6) | ((long) (z & 0xf) << 2) | (tipo & 0x3);
        }

        private void crescer(int total) {
            if (distancias.length < total) {
                int m = total * 2;
                distancias = new long[m];
                porChave = new long[m];
                chaveR = new long[m];
                simR = new boolean[m];
                xR = new float[m];
                yR = new float[m];
            }
            if (nChaves.length < total) {
                int m = total * 2;
                nChaves = new long[m];
                nDentro = new boolean[m];
                nX = new float[m];
                nY = new float[m];
            }
        }

        int escolher(double lx, double ly, int total, int[] xs, int[] ys, int[] zs, int[] tipos, boolean[] manter, int teto, int margem) {
            crescer(total);
            for (int i = 0; i < total; i++) {
                double dx = xs[i] + 0.5 - lx;
                double dy = ys[i] + 0.5 - ly;
                distancias[i] = ((long) ((dx * dx + dy * dy) * 1024.0) << 20) | i;
            }
            ordenar(distancias, total);
            int maximo = teto + margem;
            int ficam = 0;
            for (int r = 0; r < total; r++) {
                int i = (int) (distancias[r] & 0xfffffL);
                long k = chave(xs[i], ys[i], zs[i], tipos[i]);
                int pos = java.util.Arrays.binarySearch(chaves, 0, n, k);
                boolean conhecido = pos >= 0;
                boolean antes = conhecido && dentro[pos];
                float tx = conhecido ? trocaX[pos] : Float.NaN;
                float ty = conhecido ? trocaY[pos] : Float.NaN;
                boolean preso = !Float.isNaN(tx) && Math.hypot(lx - tx, ly - ty) < trava;
                chaveR[r] = k;
                xR[r] = tx;
                yR[r] = ty;
                simR[r] = antes && (r < maximo || preso);
                if (simR[r]) {
                    ficam++;
                }
                distancias[r] = (distancias[r] & 0xfffffL) | ((long) (antes ? 1 : 0) << 62) | ((long) (preso ? 1 : 0) << 61) | ((long) r << 20);
            }
            for (int r = total - 1; r >= 0 && ficam > maximo; r--) {
                boolean preso = ((distancias[r] >>> 61) & 1L) != 0;
                if (simR[r] && !preso) {
                    simR[r] = false;
                    ficam--;
                }
            }
            for (int r = total - 1; r >= 0 && ficam > maximo; r--) {
                if (simR[r]) {
                    simR[r] = false;
                    ficam--;
                }
            }
            for (int r = 0; r < total && r < teto && ficam < maximo; r++) {
                boolean antes = ((distancias[r] >>> 62) & 1L) != 0;
                boolean preso = ((distancias[r] >>> 61) & 1L) != 0;
                if (!antes && !preso) {
                    simR[r] = true;
                    ficam++;
                }
            }
            for (int r = 0; r < total; r++) {
                boolean antes = ((distancias[r] >>> 62) & 1L) != 0;
                if (simR[r] != antes) {
                    xR[r] = (float) lx;
                    yR[r] = (float) ly;
                }
                distancias[r] &= 0xfffffL;
            }
            for (int r = 0; r < total; r++) {
                manter[(int) (distancias[r] & 0xfffffL)] = simR[r];
                porChave[r] = (chaveR[r] << 20) | r;
            }
            ordenar(porChave, total);
            int m = 0;
            for (int j = 0; j < total; j++) {
                int r = (int) (porChave[j] & 0xfffffL);
                if (m > 0 && nChaves[m - 1] == chaveR[r]) {
                    continue;
                }
                nChaves[m] = chaveR[r];
                nDentro[m] = simR[r];
                nX[m] = xR[r];
                nY[m] = yR[r];
                m++;
            }
            long[] tc = chaves;
            chaves = nChaves;
            nChaves = tc;
            boolean[] td = dentro;
            dentro = nDentro;
            nDentro = td;
            float[] t1 = trocaX;
            trocaX = nX;
            nX = t1;
            float[] t2 = trocaY;
            trocaY = nY;
            nY = t2;
            n = m;
            return ficam;
        }
    }

    private static final class Vaga {
        int vbo;
        long bytes;
        FloatBuffer dados;
        long versao = Long.MIN_VALUE;
        double cx;
        double cy;
        double raio;
        double ox;
        double oy;
        int chave;
        int nivel;
        int opcoes = -1;
        int objetos;
        int arvores;
        int balanca;
        double altura = -1.0;
        int vboPlanos;
        long bytesPlanos;
        FloatBuffer planos;
        int cercas;
        int telas;
        int[] pLoteTex = new int[16];
        int[] pLotePrimeiro = new int[16];
        int[] pLoteQuantos = new int[16];
        int[] pLoteVeu = new int[16];
        int nPLotes;
        int[] loteTex = new int[16];
        int[] lotePrimeiro = new int[16];
        int[] loteQuantos = new int[16];
        int nLotes;
        int cortados;
        final Teto teto = new Teto();
    }

    private final Vaga[] vagas = new Vaga[SMBShadowLuzesGL.VAGAS];
    private SMBShadowProgramas.Programa prog;
    private SMBShadowProgramas.Programa progPlano;
    private Object[] planoP = new Object[256];
    private long[] planoOrdem = new long[256];
    private int nPlanos;
    private final float[] m = new float[16];
    private FloatBuffer m16;
    private long refeitas;
    private Object[] candMapa = new Object[256];
    private int[] candX = new int[256];
    private int[] candY = new int[256];
    private int[] candZ = new int[256];
    private int[] candTipo = new int[256];
    private int[] candLargura = new int[256];
    private int[] candAltura = new int[256];
    private int[] candVento = new int[256];
    private long[] ordem = new long[256];
    private boolean[] manter = new boolean[256];
    private int nCand;
    private final float[] cartao = new float[VERTICES * CARTAO_FLOATS];

    SMBShadowLuzesEstatico() {
        for (int i = 0; i < vagas.length; i++) {
            vagas[i] = new Vaga();
        }
    }

    long vram() {
        long b = 0L;
        for (Vaga v : vagas) {
            b += v.bytes + v.bytesPlanos;
        }
        return b;
    }

    long refeitas() {
        return refeitas;
    }

    int objetos(int vaga) {
        return vagas[vaga].objetos;
    }

    static int opcoes() {
        return (SMBShadowEstado.luzesRelevo() ? 1 : 0) | (SMBShadowEstado.luzesCopa() ? 2 : 0) | (SMBShadowEstado.moitas() ? 4 : 0)
                | (SMBShadowEstado.canteiros() ? 8 : 0) | (SMBShadowEstado.luzesVegetacao() ? 32 : 0) | (SMBShadowEstado.luzesCercas() ? 64 : 0)
                | (SMBShadowEstado.luzesTelas() ? 128 : 0);
    }

    int cortados(int vaga) {
        return vagas[vaga].cortados;
    }

    static int opcoes(boolean tocha) {
        int op = opcoes();
        return tocha && !SMBShadowEstado.luzesTelasTocha() ? op & ~128 : op;
    }

    int balanca(int vaga) {
        return vagas[vaga].balanca;
    }

    static boolean copaAbaixoDaLuz(float moy, float maltura, int alturaCanvas, double alturaLuz) {
        double base = (alturaCanvas - 32.0 - (moy + maltura)) / 192.0 * SMBShadowConta.ANDAR;
        return base < alturaLuz - 0.05;
    }

    static boolean precisaRefazer(double cx, double cy, double raio, double lx, double ly, double novoRaio) {
        return Math.hypot(lx - cx, ly - cy) > MOVER || Math.abs(novoRaio - raio) > 0.5;
    }

    static boolean noAlcance(double objX, double objY, double lx, double ly, double raio) {
        double dx = objX + 0.5 - lx;
        double dy = objY + 0.5 - ly;
        double alcance = raio + MARGEM + MOVER;
        return dx * dx + dy * dy <= alcance * alcance;
    }

    int desenhar(int vaga, int chave, SMBShadowCena cena, SMBShadowRetrato r, double lx, double ly, double raio, int nivel,
            Matrix4f matriz, double altura, SMBShadowProgramas programas, boolean tocha) {
        if (cena == null) {
            return 0;
        }
        Vaga v = vagas[vaga];
        double ox = r.origemX();
        double oy = r.origemY();
        int op = opcoes(tocha) | (r.arvores ? 16 : 0);
        if (v.chave != chave) {
            v.teto.limpar();
        }
        if (v.versao != cena.versao || v.chave != chave || v.nivel != nivel || v.ox != ox || v.oy != oy || v.opcoes != op
                || Math.abs(v.altura - altura) > 0.05 || precisaRefazer(v.cx, v.cy, v.raio, lx, ly, raio)) {
            montar(v, cena, lx, ly, raio, nivel, ox, oy, op, altura, tocha);
            v.chave = chave;
            refeitas++;
        }
        if (v.nLotes == 0 && v.nPLotes == 0) {
            return 0;
        }
        if (v.nPLotes > 0) {
            desenharPlanos(v, matriz, programas);
        }
        if (v.nLotes == 0) {
            return v.cercas + v.telas;
        }
        if (prog == null) {
            prog = programas.obter(SMBShadowProgramas.ARVORE, SMBShadowProgramas.ARVORE);
        }
        if (m16 == null) {
            m16 = MemoryUtil.memAllocFloat(16);
        }
        SMBShadowProgramas.Programa p = prog;
        GL20.glUseProgram(p.id);
        matriz.get(m);
        m16.clear();
        m16.put(m).flip();
        GL20.glUniformMatrix4fv(p.local("uMatLuz"), false, m16);
        GL20.glUniform1i(p.local("uModoLuz"), 1);
        GL20.glUniform2f(p.local("uPosLuz"), (float) (lx - ox), (float) (ly - oy));
        GL20.glUniform1f(p.local("uRecuoLuz"), 1.0f);
        GL20.glUniform2f(p.local("uDeslocLote"), 0f, 0f);
        GL20.glUniform2f(p.local("uLuzDir"), 0f, 1f);
        GL20.glUniform2f(p.local("uSenCos"), 1f, 0f);
        GL20.glUniform1fv(p.local("uVento"), r.vento);
        GL20.glUniform1f(p.local("uLimiar"), 0.5f);
        GL20.glUniform1f(p.local("uCorteTronco"), SMBShadowCena.SEM_CORTE);
        GL20.glUniform1f(p.local("uContato"), 0.0f);
        GL20.glUniform1i(p.local("uCor"), 0);
        GL20.glUniform1i(p.local("uModoVeu"), 0);
        GL20.glUniform1f(p.local("uAlturaCapim"), 0.1f);
        GL20.glUniform1f(p.local("uDensidadeCapim"), 0f);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, v.vbo);
        int passo = CARTAO_FLOATS * 4;
        for (int i = 0; i < 5; i++) {
            GL20.glEnableVertexAttribArray(i);
        }
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, passo, 0L);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, passo, 8L);
        GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, passo, 20L);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_FLOAT, false, passo, 28L);
        GL20.glVertexAttribPointer(4, 2, GL11.GL_FLOAT, false, passo, 44L);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        for (int k = 0; k < v.nLotes; k++) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, v.loteTex[k]);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, v.lotePrimeiro[k] * VERTICES, v.loteQuantos[k] * VERTICES);
        }
        for (int i = 0; i < 5; i++) {
            GL20.glDisableVertexAttribArray(i);
        }
        GL20.glUniform1f(p.local("uRecuoLuz"), 0.0f);
        GL20.glUniform1i(p.local("uModoLuz"), 0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        return v.objetos + v.arvores + v.cercas + v.telas - v.cortados;
    }

    private void desenharPlanos(Vaga v, Matrix4f matriz, SMBShadowProgramas programas) {
        if (progPlano == null) {
            progPlano = programas.obter(SMBShadowProgramas.PLANO, SMBShadowProgramas.PLANO);
        }
        if (m16 == null) {
            m16 = MemoryUtil.memAllocFloat(16);
        }
        SMBShadowProgramas.Programa p = progPlano;
        GL20.glUseProgram(p.id);
        matriz.get(m);
        m16.clear();
        m16.put(m).flip();
        GL20.glUniformMatrix4fv(p.local("uMatLuz"), false, m16);
        GL20.glUniform1i(p.local("uModoLuz"), 1);
        GL20.glUniform2f(p.local("uDeslocLote"), 0f, 0f);
        GL20.glUniform1f(p.local("uLimiar"), 0.5f);
        GL20.glUniform1i(p.local("uCor"), 0);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, v.vboPlanos);
        int passo = SMBShadowMapa.PLANO_FLOATS * 4;
        for (int i = 0; i < 5; i++) {
            GL20.glEnableVertexAttribArray(i);
        }
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, passo, 0L);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, passo, 12L);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, passo, 20L);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_FLOAT, false, passo, 36L);
        GL20.glVertexAttribPointer(4, 1, GL11.GL_FLOAT, false, passo, 52L);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int veuAtual = -1;
        for (int k = 0; k < v.nPLotes; k++) {
            if (v.pLoteVeu[k] != veuAtual) {
                veuAtual = v.pLoteVeu[k];
                GL20.glUniform1i(p.local("uVeu"), veuAtual);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, v.pLoteTex[k]);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, v.pLotePrimeiro[k] * VERTICES, v.pLoteQuantos[k] * VERTICES);
        }
        for (int i = 0; i < 5; i++) {
            GL20.glDisableVertexAttribArray(i);
        }
        GL20.glUniform1i(p.local("uVeu"), 0);
        GL20.glUniform1i(p.local("uModoLuz"), 0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    static boolean cerca(int tipo) {
        return tipo == SMBShadowCena.CERCA_N || tipo == SMBShadowCena.CERCA_W;
    }

    static boolean tela(int tipo) {
        return tipo == SMBShadowCena.VEU_N || tipo == SMBShadowCena.VEU_W;
    }

    private void planoCandidato(SMBShadowCena.Projetor p, int veu, int tex) {
        if (nPlanos == planoP.length) {
            planoP = java.util.Arrays.copyOf(planoP, nPlanos * 2);
            planoOrdem = java.util.Arrays.copyOf(planoOrdem, nPlanos * 2);
        }
        planoP[nPlanos] = p;
        planoOrdem[nPlanos] = ((long) veu << 62) | ((long) tex << 32) | nPlanos;
        nPlanos++;
    }

    private void candidato(Object mapa, int x, int y, int z, int tipo, int largura, int altura, int vento, int tex) {
        if (nCand == candX.length) {
            int n = nCand * 2;
            candMapa = java.util.Arrays.copyOf(candMapa, n);
            candX = java.util.Arrays.copyOf(candX, n);
            candY = java.util.Arrays.copyOf(candY, n);
            candZ = java.util.Arrays.copyOf(candZ, n);
            candTipo = java.util.Arrays.copyOf(candTipo, n);
            candLargura = java.util.Arrays.copyOf(candLargura, n);
            candAltura = java.util.Arrays.copyOf(candAltura, n);
            candVento = java.util.Arrays.copyOf(candVento, n);
            ordem = java.util.Arrays.copyOf(ordem, n);
        }
        int i = nCand++;
        candMapa[i] = mapa;
        candX[i] = x;
        candY[i] = y;
        candZ[i] = z;
        candTipo[i] = tipo;
        candLargura[i] = largura;
        candAltura[i] = altura;
        candVento[i] = vento;
        ordem[i] = ((long) tex << 32) | i;
    }

    private void montar(Vaga v, SMBShadowCena cena, double lx, double ly, double raio, int nivel, double ox, double oy, int op, double altura, boolean tocha) {
        v.cx = lx;
        v.cy = ly;
        v.raio = raio;
        v.ox = ox;
        v.oy = oy;
        v.nivel = nivel;
        v.opcoes = op;
        v.versao = cena.versao;
        v.objetos = 0;
        v.arvores = 0;
        v.balanca = 0;
        v.altura = altura;
        v.nLotes = 0;
        nCand = 0;
        boolean objetos = (op & 1) != 0;
        boolean copa = (op & 2) != 0;
        boolean moitas = (op & 4) != 0;
        boolean canteiros = (op & 8) != 0;
        boolean arvores = (op & 16) != 0;
        boolean vegetacao = (op & 32) != 0;
        boolean cercas = (op & 64) != 0;
        boolean telas = (op & 128) != 0;
        nPlanos = 0;
        v.cercas = 0;
        v.telas = 0;
        v.nPLotes = 0;
        double alcance = raio + MARGEM + MOVER;
        for (SMBShadowCena.Nivel n : cena.niveis) {
            if (n.z() != nivel) {
                continue;
            }
            double x0 = n.wx() * 8.0;
            double y0 = n.wy() * 8.0;
            if (lx < x0 - alcance || lx > x0 + 8.0 + alcance || ly < y0 - alcance || ly > y0 + 8.0 + alcance) {
                continue;
            }
            if (cercas || telas) {
                for (SMBShadowCena.Projetor p : n.projetores()) {
                    boolean ehCerca = cercas && cerca(p.tipo());
                    boolean ehTela = telas && tela(p.tipo());
                    if ((!ehCerca && !ehTela) || !noAlcance(p.x(), p.y(), lx, ly, raio)) {
                        continue;
                    }
                    int tex = p.cor().textura().getID();
                    if (tex == 0) {
                        continue;
                    }
                    planoCandidato(p, ehTela ? 1 : 0, tex);
                    if (ehTela) {
                        v.telas++;
                    } else {
                        v.cercas++;
                    }
                }
            }
            if (objetos) {
                for (SMBShadowCena.Projetor p : n.projetores()) {
                    boolean aceito = p.tipo() == SMBShadowCena.RELEVO || (p.tipo() == SMBShadowCena.CANTEIRO && vegetacao && canteiros);
                    if (!aceito || !noAlcance(p.x(), p.y(), lx, ly, raio)) {
                        continue;
                    }
                    SMBShadowCena.Mapa c = p.cor();
                    int tex = c.textura().getID();
                    int w = c.textura().getWidthOrig();
                    int h = c.textura().getHeightOrig();
                    if (tex == 0 || w <= 0 || h <= 0) {
                        continue;
                    }
                    candidato(c, p.x(), p.y(), p.z(), OBJETO, w, h, 0, tex);
                    v.objetos++;
                }
            }
            if (!arvores) {
                continue;
            }
            for (SMBShadowCena.Arvore a : n.arvores()) {
                if (a.tipo() == SMBShadowCena.CAPIM || (a.tipo() == SMBShadowCena.MOITA && !(vegetacao && moitas))
                        || (a.tipo() == SMBShadowCena.HORTA && !(vegetacao && canteiros)) || !noAlcance(a.x(), a.y(), lx, ly, raio)) {
                    continue;
                }
                boolean arvore = a.tipo() == SMBShadowCena.ARVORE;
                boolean algum = false;
                for (int parte = 0; parte < 2; parte++) {
                    SMBShadowCena.Mapa mapa = parte == 0 ? a.tronco() : a.copa();
                    if (mapa == null || mapa.textura().getID() == 0) {
                        continue;
                    }
                    if (parte == 1 && (!copa || !copaAbaixoDaLuz(mapa.oy(), mapa.altura(), a.altura(), altura))) {
                        continue;
                    }
                    candidato(mapa, a.x(), a.y(), a.z(), parte == 0 ? TRONCO : COPA, a.largura(), a.altura(), a.vento(), mapa.textura().getID());
                    if (parte == 1 || !arvore) {
                        v.balanca++;
                    }
                    algum = true;
                }
                if (algum) {
                    v.arvores++;
                }
            }
        }
        int nEscritos = nCand;
        v.cortados = 0;
        if (tocha) {
            if (manter.length < nCand) {
                manter = new boolean[nCand * 2];
            }
            v.teto.escolher(lx, ly, nCand, candX, candY, candZ, candTipo, manter, TETO_TOCHA, MARGEM_TETO);
            nEscritos = 0;
            for (int i = 0; i < nCand; i++) {
                if (manter[i]) {
                    ordem[nEscritos++] = ordem[i];
                } else {
                    candMapa[i] = null;
                }
            }
            v.cortados = nCand - nEscritos;
        } else {
            v.teto.limpar();
        }
        ordenar(ordem, nEscritos);
        int floats = Math.max(1, nEscritos * VERTICES * CARTAO_FLOATS);
        if (v.dados == null || v.dados.capacity() < floats) {
            if (v.dados != null) {
                MemoryUtil.memFree(v.dados);
            }
            v.dados = MemoryUtil.memAllocFloat(Math.max(floats, 64 * VERTICES * CARTAO_FLOATS));
        }
        FloatBuffer fb = v.dados;
        fb.clear();
        int texAtual = -1;
        int inicio = 0;
        for (int k = 0; k < nEscritos; k++) {
            int i = (int) (ordem[k] & 0xffffffffL);
            int t = (int) (ordem[k] >>> 32);
            if (t != texAtual) {
                if (k > inicio) {
                    lote(v, texAtual, inicio, k - inicio);
                }
                texAtual = t;
                inicio = k;
            }
            SMBShadowCena.Mapa mapa = (SMBShadowCena.Mapa) candMapa[i];
            escreverCartao(cartao, 0, mapa.ox(), mapa.oy(), mapa.largura(), mapa.altura(), mapa.u0(), mapa.v0(), mapa.du(), mapa.dv(),
                    (float) (candX[i] + 0.5 - ox), (float) (candY[i] + 0.5 - oy), candZ[i], candLargura[i], candAltura[i],
                    candTipo[i] == COPA ? 1.0f : 0.0f, candVento[i], candTipo[i] == OBJETO ? recuo(mapa.largura()) : RECUO_TRONCO);
            fb.put(cartao);
            candMapa[i] = null;
        }
        if (nEscritos > inicio) {
            lote(v, texAtual, inicio, nEscritos - inicio);
        }
        fb.flip();
        if (v.vbo == 0) {
            v.vbo = GL15.glGenBuffers();
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, v.vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
        v.bytes = (long) fb.remaining() * 4L;
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        montarPlanos(v, ox, oy);
    }

    private void montarPlanos(Vaga v, double ox, double oy) {
        ordenar(planoOrdem, nPlanos);
        int floats = Math.max(1, nPlanos * VERTICES * SMBShadowMapa.PLANO_FLOATS);
        if (v.planos == null || v.planos.capacity() < floats) {
            if (v.planos != null) {
                MemoryUtil.memFree(v.planos);
            }
            v.planos = MemoryUtil.memAllocFloat(Math.max(floats, 64 * VERTICES * SMBShadowMapa.PLANO_FLOATS));
        }
        FloatBuffer fb = v.planos;
        fb.clear();
        long chaveAtual = -1L;
        int inicio = 0;
        for (int k = 0; k < nPlanos; k++) {
            int i = (int) (planoOrdem[k] & 0xffffffffL);
            long chave = planoOrdem[k] >>> 32;
            if (chave != chaveAtual) {
                if (k > inicio) {
                    planoLote(v, chaveAtual, inicio, k - inicio);
                }
                chaveAtual = chave;
                inicio = k;
            }
            SMBShadowMapa.escreverPlano(fb, (SMBShadowCena.Projetor) planoP[i], ox, oy);
            planoP[i] = null;
        }
        if (nPlanos > inicio) {
            planoLote(v, chaveAtual, inicio, nPlanos - inicio);
        }
        fb.flip();
        if (v.vboPlanos == 0) {
            v.vboPlanos = GL15.glGenBuffers();
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, v.vboPlanos);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
        v.bytesPlanos = (long) fb.remaining() * 4L;
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private static void planoLote(Vaga v, long chave, int primeiro, int quantos) {
        if (v.nPLotes == v.pLoteTex.length) {
            int n = v.nPLotes * 2;
            v.pLoteTex = java.util.Arrays.copyOf(v.pLoteTex, n);
            v.pLotePrimeiro = java.util.Arrays.copyOf(v.pLotePrimeiro, n);
            v.pLoteQuantos = java.util.Arrays.copyOf(v.pLoteQuantos, n);
            v.pLoteVeu = java.util.Arrays.copyOf(v.pLoteVeu, n);
        }
        v.pLoteTex[v.nPLotes] = (int) (chave & 0x3fffffffL);
        v.pLoteVeu[v.nPLotes] = (int) (chave >>> 30);
        v.pLotePrimeiro[v.nPLotes] = primeiro;
        v.pLoteQuantos[v.nPLotes] = quantos;
        v.nPLotes++;
    }

    private static void lote(Vaga v, int tex, int primeiro, int quantos) {
        if (v.nLotes == v.loteTex.length) {
            int n = v.nLotes * 2;
            v.loteTex = java.util.Arrays.copyOf(v.loteTex, n);
            v.lotePrimeiro = java.util.Arrays.copyOf(v.lotePrimeiro, n);
            v.loteQuantos = java.util.Arrays.copyOf(v.loteQuantos, n);
        }
        v.loteTex[v.nLotes] = tex;
        v.lotePrimeiro[v.nLotes] = primeiro;
        v.loteQuantos[v.nLotes] = quantos;
        v.nLotes++;
    }

    static void ordenar(long[] a, int n) {
        int h = 1;
        while (h < n / 3) {
            h = 3 * h + 1;
        }
        while (h >= 1) {
            for (int i = h; i < n; i++) {
                long x = a[i];
                int j = i;
                while (j >= h && a[j - h] > x) {
                    a[j] = a[j - h];
                    j -= h;
                }
                a[j] = x;
            }
            h /= 3;
        }
    }

    static float recuo(float larguraSprite) {
        return Math.max(0.05f, Math.min(RECUO_MAXIMO, larguraSprite * 0.5f / PX_TILE));
    }

    static void escreverCartao(float[] f, int base, float mox, float moy, float mlargura, float maltura, float u0, float v0, float du, float dv,
            float bx, float by, float bz, int largura, int altura, float tipo, int vento, float recuo) {
        float linha = moy + maltura * 0.5f;
        int o = base;
        for (int k = 0; k < VERTICES; k++) {
            int c = k == 0 || k == 3 ? 0 : k == 1 ? 1 : k == 2 || k == 4 ? 2 : 3;
            float px = c == 0 || c == 3 ? mox : mox + mlargura;
            float py = c <= 1 ? moy : moy + maltura;
            f[o++] = px;
            f[o++] = py;
            f[o++] = bx;
            f[o++] = by;
            f[o++] = bz;
            f[o++] = u0 + (px - mox) * du;
            f[o++] = v0 + (py - moy) * dv;
            f[o++] = largura;
            f[o++] = altura;
            f[o++] = linha;
            f[o++] = tipo;
            f[o++] = vento;
            f[o++] = recuo;
        }
    }

    void liberar() {
        for (Vaga v : vagas) {
            if (v.vbo != 0) {
                GL15.glDeleteBuffers(v.vbo);
                v.vbo = 0;
            }
            if (v.dados != null) {
                MemoryUtil.memFree(v.dados);
                v.dados = null;
            }
            if (v.vboPlanos != 0) {
                GL15.glDeleteBuffers(v.vboPlanos);
                v.vboPlanos = 0;
            }
            if (v.planos != null) {
                MemoryUtil.memFree(v.planos);
                v.planos = null;
            }
            v.bytesPlanos = 0;
            v.nPLotes = 0;
            v.bytes = 0;
            v.nLotes = 0;
            v.versao = Long.MIN_VALUE;
            v.opcoes = -1;
        }
        if (m16 != null) {
            MemoryUtil.memFree(m16);
            m16 = null;
        }
        prog = null;
        progPlano = null;
        java.util.Arrays.fill(candMapa, null);
        java.util.Arrays.fill(planoP, null);
    }
}
