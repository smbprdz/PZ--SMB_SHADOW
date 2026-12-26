package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Locale;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryUtil;

final class SMBShadowLuzesGL {
    static final int VAGAS = 8;
    private static final int LADO = SMBShadowLuzes.LADO;
    private static final int LINHAS = LADO * SMBShadowLuzes.NIVEIS;
    private static final double TROCA = 1.25;
    private static final double MARGEM_PROTEGIDA = 1.0;
    private static final double ENTRADA_S = 0.4;
    static final double SAIDA_S = 0.4;
    static final double JANELA_TOCHA = 12.0;
    static final float[] TAMANHO = {0.12f, 0.25f, 0.10f, 0.12f, 0.40f, 0.35f, 0.30f, 0.10f, 0.05f, 0.08f};

    private int texMapas;
    private int fbo;
    private int texParadas;
    private int fboParadas;
    private final boolean[] paradaValida = new boolean[VAGAS];
    private final int[] paradaChave = new int[VAGAS];
    private final float[] paradaPos = new float[VAGAS * 3];
    private final float[] paradaDir = new float[VAGAS * 3];
    private final int[] paradaOpcoes = new int[VAGAS];
    private final long[] paradaTempo = new long[VAGAS];
    static final long VENTO_PASSO_NS = 100_000_000L;
    private final long[] paradaVersao = new long[VAGAS];
    private final double[] paradaOrigem = new double[VAGAS * 2];
    private final int[] paradaObjetos = new int[VAGAS];
    private long paradasRefeitas;
    private int amostradorBruto;
    private int resolucao;
    private int camadas;
    private int texQuadA;
    private int texQuadB;
    private ByteBuffer quadA;
    private ByteBuffer quadB;
    private final boolean[] linhaSuja = new boolean[LINHAS];
    private boolean tudoSujo = true;
    private final float[] ambExt = {0.2f, 0.2f, 0.2f};
    private final float[] ambInt = {0.1f, 0.1f, 0.1f};
    private boolean temAmbExt;
    private boolean temAmbInt;
    static final double AMBIENTE_TAU_S = 0.3;
    static final int AMBIENTE_AMOSTRAS = 4;
    static final double AMBIENTE_ESPERA_S = 1.0;
    private final int[] histExt = new int[256];
    private final int[] histInt = new int[256];
    private final float[] somaExt = new float[256 * 3];
    private final float[] somaInt = new float[256 * 3];
    private int nAmbExt;
    private int nAmbInt;
    private int ambOcultas;
    private int ambUsadasExt;
    private long ambNsExt;
    private long ambNsInt;

    private final int[] vagaChave = new int[VAGAS];
    private final int[] vagaLuz = new int[VAGAS];
    private final double[] vagaNota = new double[VAGAS];
    private final double[] vagaPeso = new double[VAGAS];
    private final boolean[] vagaSaindo = new boolean[VAGAS];
    private int nVagas;
    private long ultimoNs;
    private long trocas;
    private final double[] nota = new double[SMBShadowLuzes.MAX_LUZES];
    private final boolean[] escolhida = new boolean[SMBShadowLuzes.MAX_LUZES];
    private final double[] distancia = new double[SMBShadowLuzes.MAX_LUZES];
    private final boolean[] protegida = new boolean[SMBShadowLuzes.MAX_LUZES];
    private final int[] cobre = new int[SMBShadowLuzes.MAX_LUZES];

    private int nAtivas;
    private final int[] ativaVaga = new int[VAGAS];
    private final Matrix4f[] matriz = new Matrix4f[VAGAS];
    private final Matrix4f mundo = new Matrix4f();
    private final Matrix4f tmp = new Matrix4f();
    private final float[] pos = new float[VAGAS * 4];
    private final float[] cor = new float[VAGAS * 4];
    private final float[] dir = new float[VAGAS * 4];
    private final int[] cod = new int[VAGAS * 2];
    private final float[] suave = new float[VAGAS * 4];
    private final float[] texel = new float[VAGAS];
    private final int[] corposDesenhados = new int[VAGAS];
    private FloatBuffer m16;
    private long registrosAplicados;
    private final SMBShadowLuzesEstatico estatico = new SMBShadowLuzesEstatico();
    private final int[] objetosDesenhados = new int[VAGAS];
    private final int[] exVeiculoVaga = new int[VAGAS];
    private int linhasSubidas;
    private final float[] kCod = new float[256];
    private final int[] nCal = new int[256];
    private final int[] codLuz = new int[256];
    private int ultimasVagas;

    SMBShadowLuzesGL() {
        for (int i = 0; i < VAGAS; i++) {
            matriz[i] = new Matrix4f();
        }
        java.util.Arrays.fill(codLuz, -1);
    }

    int ativas() {
        return nAtivas;
    }

    void apagar() {
        nAtivas = 0;
    }

    long vram() {
        long mapas = (long) resolucao * resolucao * 2L * camadas * (texParadas != 0 ? 3L : 2L);
        long quad = texQuadA == 0 ? 0L : 2L * LADO * LINHAS * 4L;
        return mapas + quad + estatico.vram();
    }

    boolean temRecursos() {
        return texMapas != 0 || texQuadA != 0 || estatico.vram() > 0L;
    }

    String vramTexto() {
        long mapas = (long) resolucao * resolucao * 2L * camadas * 2L;
        long paradas = texParadas != 0 ? mapas / 2L : 0L;
        long quad = texQuadA == 0 ? 0L : 2L * LADO * LINHAS * 4L;
        return String.format(Locale.ROOT, "luzMapas%.1f:luzParadas%.1f:luzQuadrados%.1f:luzEstatico%.1f", mapas / 1048576.0, paradas / 1048576.0,
                quad / 1048576.0, estatico.vram() / 1048576.0);
    }

    String texto() {
        StringBuilder s = new StringBuilder(256);
        s.append(String.format(Locale.ROOT, "vagas%d:ativas%d:trocas%d:registros%d:linhas%d:paradasRefeitas%d:estaticoRefeito%d:ambExt%.3f,%.3f,%.3f:ambInt%.3f,%.3f,%.3f:ambAmostras%d:ambOcultas%d:res%d", nVagas, nAtivas, trocas,
                registrosAplicados, linhasSubidas, paradasRefeitas, estatico.refeitas(), ambExt[0], ambExt[1], ambExt[2], ambInt[0], ambInt[1], ambInt[2], ambUsadasExt, ambOcultas, resolucao));
        for (int a = 0; a < nAtivas; a++) {
            int o = a * 4;
            s.append(String.format(Locale.ROOT, ":v%d_%.2f_%.2f_h%.2f_r%.1f_c%.2f,%.2f,%.2f_cone%.2f_cod%d,%d_peso%.2f_corpos%d_objetos%d_k%.3f_n%d_corte%d_ex%d", a, pos[o], pos[o + 1], pos[o + 2],
                    pos[o + 3], cor[o], cor[o + 1], cor[o + 2], cor[o + 3], cod[a * 2], cod[a * 2 + 1], dir[o + 3], corposDesenhados[a], objetosDesenhados[a],
                    kCod[cod[a * 2] & 255], nCal[cod[a * 2] & 255], estatico.cortados(a), exVeiculoVaga[a]));
        }
        return s.toString();
    }

    void aplicarRegistros(SMBShadowRetrato r) {
        garantirQuadros();
        float[] l = r.luzes;
        for (int i = 0; i < r.nLuzes; i++) {
            int o = i * SMBShadowLuzes.LUZ_FLOATS;
            codLuz[((int) l[o + 11]) & 255] = i;
            codLuz[((int) l[o + 12]) & 255] = i;
        }
        codLuz[0] = -1;
        int cx = (int) Math.floor(r.camX);
        int cy = (int) Math.floor(r.camY);
        double queda = SMBShadowEstado.luzesQueda();
        int[] reg = r.registros;
        for (int k = 0; k < r.nRegistros; k++) {
            int idx = reg[k * SMBShadowLuzes.REG_INTS] & (SMBShadowLuzes.CELULAS - 1);
            int paredes = reg[k * SMBShadowLuzes.REG_INTS] >>> SMBShadowLuzes.BITS_CELULA;
            int a = reg[k * SMBShadowLuzes.REG_INTS + 1];
            int b = reg[k * SMBShadowLuzes.REG_INTS + 2];
            int nivel = (idx >>> 16) & 7;
            int linha = nivel * LADO + ((idx >>> 8) & 255);
            int coluna = idx & 255;
            int off = (linha * LADO + coluna) * 4;
            int cont = (a >>> 24) & 7;
            int ext = (a >>> 27) & 1;
            quadA.put(off, (byte) (a & 255));
            quadA.put(off + 1, (byte) ((a >>> 8) & 255));
            quadA.put(off + 2, (byte) ((a >>> 16) & 255));
            quadA.put(off + 3, marcas(cont, ext == 1, paredes, a >>> 28, b));
            quadB.putInt(off, cont == 1 ? 0 : b);
            linhaSuja[linha] = true;
            int c0 = b & 255;
            if (cont == 2 && c0 != 0 && (b >>> 8) == 0 && codLuz[c0] >= 0) {
                calibrar(r, codLuz[c0], c0, idx, a, ext, cx, cy, queda);
            }
            if (cont == 1) {
                if (b != 0) {
                    ambOcultas++;
                } else {
                    amostrarAmbiente(ext == 1, a);
                }
            }
        }
        registrosAplicados += r.nRegistros;
        long agoraNs = System.nanoTime();
        if (ambNsExt == 0L) {
            ambNsExt = agoraNs;
        }
        if (ambNsInt == 0L) {
            ambNsInt = agoraNs;
        }
        double dtExt = (agoraNs - ambNsExt) / 1.0e9;
        double dtInt = (agoraNs - ambNsInt) / 1.0e9;
        if (fecharAmbiente(histExt, somaExt, nAmbExt, ambExt, temAmbExt, dtExt)) {
            ambUsadasExt = nAmbExt;
            temAmbExt = true;
            nAmbExt = 0;
            ambNsExt = agoraNs;
        }
        if (fecharAmbiente(histInt, somaInt, nAmbInt, ambInt, temAmbInt, dtInt)) {
            temAmbInt = true;
            nAmbInt = 0;
            ambNsInt = agoraNs;
        }
        for (int i = 0; i < r.nLuzes; i++) {
            int o = i * SMBShadowLuzes.LUZ_FLOATS;
            codLuz[((int) l[o + 11]) & 255] = -1;
            codLuz[((int) l[o + 12]) & 255] = -1;
        }
        if (!temAmbExt) {
            float a = Math.max(0.02f, Math.min(1.0f, r.ambienteJogo));
            ambExt[0] = a;
            ambExt[1] = a;
            ambExt[2] = a;
        }
        if (!temAmbInt) {
            ambInt[0] = ambExt[0] * 0.6f;
            ambInt[1] = ambExt[1] * 0.6f;
            ambInt[2] = ambExt[2] * 0.6f;
        }
        subirLinhas();
    }

    static byte marcas(int cont, boolean ext, int paredes, int bloco, int codigos) {
        if (cont == 0) {
            return (byte) (bloco << 4);
        }
        int comCodigo = 0;
        for (int k = 0; k < 4; k++) {
            comCodigo += (codigos >>> (8 * k) & 255) != 0 ? 1 : 0;
        }
        int sobra = cont - 1 > (cont == 1 ? 0 : comCodigo) ? 1 : 0;
        return (byte) (1 + sobra + 2 * (ext ? 0 : 1 + paredes) | bloco << 4);
    }

    private void amostrarAmbiente(boolean ext, int a) {
        int rr = a & 255;
        int gg = (a >>> 8) & 255;
        int bb = (a >>> 16) & 255;
        int luma = Math.min(255, (int) (0.2126 * rr + 0.7152 * gg + 0.0722 * bb + 0.5));
        int[] hist = ext ? histExt : histInt;
        float[] soma = ext ? somaExt : somaInt;
        hist[luma]++;
        soma[luma * 3] += rr / 255.0f;
        soma[luma * 3 + 1] += gg / 255.0f;
        soma[luma * 3 + 2] += bb / 255.0f;
        if (ext) {
            nAmbExt++;
        } else {
            nAmbInt++;
        }
    }

    static boolean fecharAmbiente(int[] hist, float[] soma, int n, float[] alvo, boolean tem, double dt) {
        if (n <= 0 || (n < AMBIENTE_AMOSTRAS && dt < AMBIENTE_ESPERA_S)) {
            return false;
        }
        int meio = (n + 1) / 2;
        int conta = 0;
        int mediana = 0;
        for (int i = 0; i < 256; i++) {
            conta += hist[i];
            if (conta >= meio) {
                mediana = i;
                break;
            }
        }
        float k = 1.0f / hist[mediana];
        float rr = soma[mediana * 3] * k;
        float gg = soma[mediana * 3 + 1] * k;
        float bb = soma[mediana * 3 + 2] * k;
        java.util.Arrays.fill(hist, 0);
        java.util.Arrays.fill(soma, 0.0f);
        if (!tem) {
            alvo[0] = rr;
            alvo[1] = gg;
            alvo[2] = bb;
            return true;
        }
        double peso = Math.min(1.0, n / (double) AMBIENTE_AMOSTRAS);
        float f = (float) (peso * (1.0 - Math.exp(-Math.min(dt, AMBIENTE_ESPERA_S) / AMBIENTE_TAU_S)));
        alvo[0] += (rr - alvo[0]) * f;
        alvo[1] += (gg - alvo[1]) * f;
        alvo[2] += (bb - alvo[2]) * f;
        return true;
    }

    private void calibrar(SMBShadowRetrato r, int i, int cod, int idx, int a, int ext, int cx, int cy, double queda) {
        float[] l = r.luzes;
        int o = i * SMBShadowLuzes.LUZ_FLOATS;
        int xl = idx & 255;
        int yl = (idx >>> 8) & 255;
        int x = cx + (((xl - (cx & 255)) + 128) & 255) - 128;
        int y = cy + (((yl - (cy & 255)) + 128) & 255) - 128;
        double dx = x - l[o];
        double dy = y - l[o + 1];
        double d = Math.sqrt(dx * dx + dy * dy);
        double raio = l[o + 4];
        if (d >= raio) {
            return;
        }
        double cone = 1.0;
        if (l[o + 10] > -1.5f && d > 1e-3) {
            double c = (dx * l[o + 8] + dy * l[o + 9]) / d;
            if (c < l[o + 10] + 0.08) {
                return;
            }
        }
        double w = l[o + 6] * Math.pow(1.0 - d / raio, queda) * cone;
        double t = ((a >>> 8) & 255) / 255.0;
        if (w < 0.08 || t > 0.97) {
            return;
        }
        double amb = ext == 1 ? ambExt[1] : ambInt[1];
        double razao = Math.max(0.05, Math.min(4.0, (t - amb) / w));
        kCod[cod] = nCal[cod] == 0 ? (float) razao : kCod[cod] + (float) ((razao - kCod[cod]) * 0.1);
        nCal[cod]++;
    }

    private float medida(int cod1, int cod2) {
        return nCal[cod1] >= 8 ? kCod[cod1] : (cod2 != 0 && nCal[cod2] >= 8 ? kCod[cod2] : 1.0f);
    }

    private float escala(int cod1, int cod2) {
        return (float) SMBShadowEstado.luzesEscala();
    }

    private void garantirQuadros() {
        if (texQuadA != 0) {
            return;
        }
        quadA = MemoryUtil.memCalloc(LADO * LINHAS * 4);
        quadB = MemoryUtil.memCalloc(LADO * LINHAS * 4);
        texQuadA = criarQuadro();
        texQuadB = criarQuadro();
        tudoSujo = true;
        SMBShadowLuzes.reenviar();
    }

    private static int criarQuadro() {
        int t = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, t);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, LADO, LINHAS, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return t;
    }

    private void subirLinhas() {
        linhasSubidas = 0;
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        int i = 0;
        while (i < LINHAS) {
            if (!tudoSujo && !linhaSuja[i]) {
                i++;
                continue;
            }
            int j = i;
            while (j < LINHAS && (tudoSujo || linhaSuja[j])) {
                linhaSuja[j] = false;
                j++;
            }
            int n = j - i;
            int off = i * LADO * 4;
            quadA.position(off).limit(off + n * LADO * 4);
            quadB.position(off).limit(off + n * LADO * 4);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texQuadA);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, i, LADO, n, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, quadA);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texQuadB);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, i, LADO, n, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, quadB);
            quadA.clear();
            quadB.clear();
            linhasSubidas += n;
            i = j;
        }
        tudoSujo = false;
    }

    void preparar(SMBShadowRetrato r, SMBShadowCorpos corpos, SMBShadowProgramas programas, SMBShadowTempoGPU tempo) {
        nAtivas = 0;
        SMBShadowLuzes.publicarInicio(luma(ambExt), luma(ambInt), (float) SMBShadowEstado.luzesForca(), (float) SMBShadowEstado.luzesQueda());
        escolher(r);
        if (nVagas == 0) {
            SMBShadowLuzes.publicarFim();
            return;
        }
        int res = SMBShadowEstado.luzesResolucao();
        int quer = Math.min(VAGAS, Math.max(2, r.luzesSombra));
        if (texMapas == 0 || res != resolucao || quer > camadas) {
            criarMapas(res, quer);
        }
        if (m16 == null) {
            m16 = MemoryUtil.memAllocFloat(16);
        }
        if (tempo != null) {
            tempo.abrir(7);
        }
        corpos.coletar(r);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL20.glDrawBuffers(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        GL11.glViewport(0, 0, resolucao, resolucao);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColorMask(false, false, false, false);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
        GL11.glClearDepth(1.0);
        double ox = r.origemX();
        double oy = r.origemY();
        float[] l = r.luzes;
        for (int v = 0; v < nVagas; v++) {
            int i = vagaLuz[v];
            if (i < 0) {
                continue;
            }
            int o = i * SMBShadowLuzes.LUZ_FLOATS;
            int camada = nAtivas;
            if (camada >= camadas) {
                break;
            }
            float lx = l[o];
            float ly = l[o + 1];
            float altura = l[o + 2] - l[o + 3];
            float raio = l[o + 4];
            int tipoLuz = (int) l[o + 13];
            boolean tocha = tipoLuz == SMBShadowLuzes.LANTERNA || tipoLuz == SMBShadowLuzes.FAROL;
            double ex = janela(tipoLuz, raio);
            double avanco = l[o + 10] > -1.5f ? 0.6 * (ex - 0.5) : 0.0;
            montarMatriz(matriz[camada], lx - ox, ly - oy, l[o + 3], altura, ex, l[o + 8] * avanco, l[o + 9] * avanco);
            int objetos = 0;
            boolean comParadas = SMBShadowEstado.luzesParadas() && r.cena != null;
            if (comParadas && SMBShadowEstado.luzesCache() && SMBShadowAlvo.copiaCrua()) {
                if (texParadas == 0) {
                    criarParadas();
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                }
                int chave = (int) l[o + 14];
                int pp = camada * 3;
                int opcoes = SMBShadowLuzesEstatico.opcoes(tocha) | (r.arvores ? 16 : 0);
                long agoraNs = System.nanoTime();
                boolean balancando = estatico.balanca(camada) > 0 && ventoAtivo(r) && agoraNs - paradaTempo[camada] > VENTO_PASSO_NS;
                boolean igual = paradaValida[camada] && paradaChave[camada] == chave && Math.abs(paradaPos[pp] - lx) < 0.01f
                        && Math.abs(paradaPos[pp + 1] - ly) < 0.01f && Math.abs(paradaPos[pp + 2] - l[o + 2]) < 0.01f
                        && Math.abs(paradaDir[pp] - l[o + 8]) < 0.001f && Math.abs(paradaDir[pp + 1] - l[o + 9]) < 0.001f
                        && Math.abs(paradaDir[pp + 2] - raio) < 0.01f && paradaOpcoes[camada] == opcoes
                        && paradaVersao[camada] == r.cena.versao && paradaOrigem[camada * 2] == ox && paradaOrigem[camada * 2 + 1] == oy
                        && !balancando;
                if (!igual) {
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboParadas);
                    GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, texParadas, 0, camada);
                    GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
                    paradaObjetos[camada] = estatico.desenhar(camada, chave, r.cena, r, lx, ly, raio, (int) l[o + 19], matriz[camada], altura, programas, tocha);
                    paradaValida[camada] = true;
                    paradaChave[camada] = chave;
                    paradaPos[pp] = lx;
                    paradaPos[pp + 1] = ly;
                    paradaPos[pp + 2] = l[o + 2];
                    paradaDir[pp] = l[o + 8];
                    paradaDir[pp + 1] = l[o + 9];
                    paradaDir[pp + 2] = raio;
                    paradaOpcoes[camada] = opcoes;
                    paradaTempo[camada] = agoraNs;
                    paradaVersao[camada] = r.cena.versao;
                    paradaOrigem[camada * 2] = ox;
                    paradaOrigem[camada * 2 + 1] = oy;
                    paradasRefeitas++;
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                }
                objetos = paradaObjetos[camada];
                GL43.glCopyImageSubData(texParadas, GL30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, camada, texMapas, GL30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, camada,
                        resolucao, resolucao, 1);
                GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, texMapas, 0, camada);
            } else {
                GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, texMapas, 0, camada);
                GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
                if (comParadas) {
                    objetos = estatico.desenhar(camada, (int) l[o + 14], r.cena, r, lx, ly, raio, (int) l[o + 19], matriz[camada], altura, programas, tocha);
                }
            }
            tmp.set(matriz[camada]).mul(mundo);
            int exVeiculo = SMBShadowEstado.luzesExcluirVeiculo() ? (int) l[o + 18] - 1 : -1;
            int n = corpos.desenharLuz(tmp, lx, ly, raio, SMBShadowEstado.luzesCorposMax(), l[o + 15], l[o + 16], l[o + 17], exVeiculo,
                    programas, r);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glViewport(0, 0, resolucao, resolucao);
            GL11.glColorMask(false, false, false, false);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            if (n + objetos == 0) {
                continue;
            }
            GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, texMapas, 0, camadas + camada);
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            if (n > 0) {
                corpos.redesenharLuz(programas);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                GL11.glViewport(0, 0, resolucao, resolucao);
                GL11.glColorMask(false, false, false, false);
                GL11.glEnable(GL11.GL_DEPTH_TEST);
                GL11.glDepthMask(true);
            }
            corposDesenhados[camada] = n;
            objetosDesenhados[camada] = objetos;
            exVeiculoVaga[camada] = exVeiculo;
            int t = tipoLuz;
            int a = camada * 4;
            pos[a] = (float) (lx - ox);
            pos[a + 1] = (float) (ly - oy);
            pos[a + 2] = l[o + 2];
            pos[a + 3] = raio;
            float k = escala(((int) l[o + 11]) & 255, ((int) l[o + 12]) & 255);
            cor[a] = l[o + 5] * k;
            cor[a + 1] = l[o + 6] * k;
            cor[a + 2] = l[o + 7] * k;
            cor[a + 3] = l[o + 10];
            dir[a] = l[o + 8];
            dir[a + 1] = l[o + 9];
            dir[a + 2] = l[o + 3];
            dir[a + 3] = (float) (vagaPeso[v] * r.pesoLuzes);
            cod[camada * 2] = (int) l[o + 11];
            cod[camada * 2 + 1] = (int) l[o + 12];
            double near = 0.04;
            double far = 1.02 * altura + 0.02;
            suave[a] = (float) ((far + near) / (far - near));
            suave[a + 1] = (float) (2.0 * far * near / (far - near));
            suave[a + 2] = TAMANHO[t >= 0 && t < TAMANHO.length ? t : 0];
            suave[a + 3] = (float) (0.5 / ex);
            texel[camada] = 1.5f / resolucao;
            ativaVaga[camada] = v;
            nAtivas++;
            SMBShadowLuzes.publicar(camada, cod[camada * 2], cod[camada * 2 + 1], lx, ly, raio, luma(cor, a), dir[a], dir[a + 1], cor[a + 3], dir[a + 3],
                    l[o + 15], l[o + 16], l[o + 17], exVeiculo, corpos.limiteLuz2(), corpos.desenhados(), corpos.nDesenhados());
        }
        SMBShadowLuzes.publicarFim();
        GL11.glColorMask(true, true, true, true);
        if (tempo != null) {
            tempo.fechar();
        }
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("luzes_gl_" + erro);
        }
    }

    private static float luma(float[] c) {
        return luma(c, 0);
    }

    private static float luma(float[] c, int a) {
        return 0.2126f * c[a] + 0.7152f * c[a + 1] + 0.0722f * c[a + 2];
    }

    static void montarMatriz(Matrix4f m, double lx, double ly, double piso, double h, double ex) {
        montarMatriz(m, lx, ly, piso, h, ex, 0.0, 0.0);
    }

    static void montarMatriz(Matrix4f m, double lx, double ly, double piso, double h, double ex, double dx, double dy) {
        double near = 0.04;
        double far = 1.02 * h + 0.02;
        double a = (far + near) / (far - near);
        double b = 2.0 * far * near / (far - near);
        m.set((float) (h / ex), 0f, 0f, 0f,
                0f, (float) (h / ex), 0f, 0f,
                (float) (dx / ex), (float) (dy / ex), (float) -a, -1f,
                (float) (-(lx + dx) * h / ex), (float) (-(ly + dy) * h / ex), (float) (a * h - b), (float) h);
        m.translate(0f, 0f, (float) -piso);
    }

    static double janela(int tipo, double raio) {
        boolean tocha = tipo == SMBShadowLuzes.LANTERNA || tipo == SMBShadowLuzes.FAROL;
        return (tocha ? Math.min(raio, JANELA_TOCHA) : raio) + 0.5;
    }

    static void montarMundo(Matrix4f w) {
        w.set(-1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, -1f, 0f, 0f,
                0f, 0f, (float) SMBShadowConta.ALTURA_CAMERA, 1f);
    }

    private void escolher(SMBShadowRetrato r) {
        long agora = System.nanoTime();
        double dt = ultimoNs == 0L ? 0.0 : Math.min(0.5, (agora - ultimoNs) / 1.0e9);
        ultimoNs = agora;
        int n = r.nLuzes;
        int quer = Math.min(VAGAS, r.luzesSombra);
        float[] l = r.luzes;
        for (int i = 0; i < n; i++) {
            int o = i * SMBShadowLuzes.LUZ_FLOATS;
            double forca = 0.2126 * l[o + 5] + 0.7152 * l[o + 6] + 0.0722 * l[o + 7];
            double dx = l[o] - r.camX;
            double dy = l[o + 1] - r.camY;
            double d = Math.sqrt(dx * dx + dy * dy);
            double perto = Math.max(0.0, d - l[o + 4]);
            int t = (int) l[o + 13];
            double bonus = (t == SMBShadowLuzes.LANTERNA || t == SMBShadowLuzes.FAROL) && d < 4.0 ? 2.0 : 1.0;
            double medido = Math.max(0.1, Math.min(1.0, medida(((int) l[o + 11]) & 255, ((int) l[o + 12]) & 255)));
            nota[i] = forca * medido * Math.sqrt(l[o + 4]) * bonus / ((1.0 + d / 8.0) * (1.0 + perto / 6.0));
            distancia[i] = d;
            escolhida[i] = false;
            protegida[i] = false;
        }
        for (int v = 0; v < nVagas; v++) {
            vagaLuz[v] = -1;
            for (int i = 0; i < n; i++) {
                if ((int) l[i * SMBShadowLuzes.LUZ_FLOATS + 14] == vagaChave[v] && !escolhida[i]) {
                    vagaLuz[v] = i;
                    vagaNota[v] = nota[i];
                    escolhida[i] = true;
                    break;
                }
            }
        }
        proteger(r, n, quer - 1);
        int w = 0;
        for (int v = 0; v < nVagas; v++) {
            if (vagaLuz[v] >= 0 && w < quer && !(vagaSaindo[v] && vagaPeso[v] <= 0.0)) {
                vagaChave[w] = vagaChave[v];
                vagaLuz[w] = vagaLuz[v];
                vagaNota[w] = vagaNota[v];
                vagaPeso[w] = vagaPeso[v];
                vagaSaindo[w] = vagaSaindo[v];
                w++;
            } else if (vagaLuz[v] >= 0) {
                escolhida[vagaLuz[v]] = false;
            }
        }
        nVagas = w;
        while (true) {
            int melhor = -1;
            for (int i = 0; i < n; i++) {
                if (!escolhida[i] && nota[i] > 1.0e-4 && (melhor < 0 || nota[i] > nota[melhor])) {
                    melhor = i;
                }
            }
            if (melhor < 0) {
                break;
            }
            if (nVagas < quer) {
                entrar(nVagas, melhor, l);
                nVagas++;
                continue;
            }
            int pior = -1;
            boolean saindo = false;
            for (int v = 0; v < nVagas; v++) {
                saindo |= vagaSaindo[v];
                if (!vagaSaindo[v] && !protegida[vagaLuz[v]] && (pior < 0 || vagaNota[v] < vagaNota[pior])) {
                    pior = v;
                }
            }
            if (!saindo && pior >= 0 && nota[melhor] > TROCA * vagaNota[pior]) {
                vagaSaindo[pior] = true;
                trocas++;
            }
            break;
        }
        for (int v = 0; v < nVagas; v++) {
            vagaPeso[v] = rampa(vagaPeso[v], vagaSaindo[v], dt);
        }
        ultimasVagas = nVagas;
    }

    private void proteger(SMBShadowRetrato r, int n, int maximo) {
        float[] l = r.luzes;
        int nivel = (int) Math.floor(r.camZ);
        int c = 0;
        for (int i = 0; i < n; i++) {
            int o = i * SMBShadowLuzes.LUZ_FLOATS;
            int t = (int) l[o + 13];
            if (escolhida[i] && nota[i] > 1.0e-4 && t != SMBShadowLuzes.LANTERNA && t != SMBShadowLuzes.FAROL && (int) l[o + 19] == nivel
                    && distancia[i] < l[o + 4] + MARGEM_PROTEGIDA) {
                cobre[c++] = i;
            }
        }
        for (int k = 0; k < maximo && k < c; k++) {
            int perto = k;
            for (int j = k + 1; j < c; j++) {
                if (distancia[cobre[j]] < distancia[cobre[perto]]) {
                    perto = j;
                }
            }
            int i = cobre[perto];
            cobre[perto] = cobre[k];
            cobre[k] = i;
            protegida[i] = true;
        }
        for (int v = 0; v < nVagas; v++) {
            if (vagaLuz[v] >= 0 && protegida[vagaLuz[v]]) {
                vagaSaindo[v] = false;
            }
        }
    }

    private static boolean ventoAtivo(SMBShadowRetrato r) {
        for (int i = 1; i < r.nVento; i++) {
            if (r.vento[i] != 0.0f) {
                return true;
            }
        }
        return false;
    }

    static double rampa(double peso, boolean saindo, double dt) {
        return saindo ? Math.max(0.0, peso - dt / SAIDA_S) : Math.min(1.0, peso + dt / ENTRADA_S);
    }

    private void entrar(int v, int i, float[] l) {
        vagaChave[v] = (int) l[i * SMBShadowLuzes.LUZ_FLOATS + 14];
        vagaLuz[v] = i;
        vagaNota[v] = nota[i];
        vagaPeso[v] = 0.0;
        vagaSaindo[v] = false;
        escolhida[i] = true;
    }

    private void criarMapas(int res, int n) {
        liberarMapas();
        resolucao = res;
        camadas = n;
        texMapas = GL11.glGenTextures();
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, texMapas);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL14.GL_DEPTH_COMPONENT16, res, res, n * 2, 0, GL11.GL_DEPTH_COMPONENT,
                GL11.GL_UNSIGNED_SHORT, (ByteBuffer) null);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL14.GL_TEXTURE_COMPARE_MODE, GL30.GL_COMPARE_REF_TO_TEXTURE);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL14.GL_TEXTURE_COMPARE_FUNC, GL11.GL_LEQUAL);
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, 0);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, texMapas, 0, 0);
        GL20.glDrawBuffers(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        int estado = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (estado != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("luzes_fbo_incompleto_" + Integer.toHexString(estado));
        }
        java.util.Arrays.fill(paradaValida, false);
        if (amostradorBruto == 0) {
            amostradorBruto = GL33.glGenSamplers();
            GL33.glSamplerParameteri(amostradorBruto, GL14.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        }
        montarMundo(mundo);
    }

    private void criarParadas() {
        texParadas = GL11.glGenTextures();
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, texParadas);
        GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL14.GL_DEPTH_COMPONENT16, resolucao, resolucao, camadas, 0, GL11.GL_DEPTH_COMPONENT,
                GL11.GL_UNSIGNED_SHORT, (ByteBuffer) null);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, 0);
        fboParadas = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboParadas);
        GL30.glFramebufferTextureLayer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, texParadas, 0, 0);
        GL20.glDrawBuffers(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        java.util.Arrays.fill(paradaValida, false);
    }

    void ligarTexturas() {
        GL13.glActiveTexture(GL13.GL_TEXTURE8);
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, nAtivas > 0 ? texMapas : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE9);
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, nAtivas > 0 ? texMapas : 0);
        GL33.glBindSampler(9, amostradorBruto);
        GL13.glActiveTexture(GL13.GL_TEXTURE10);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texQuadA);
        GL13.glActiveTexture(GL13.GL_TEXTURE11);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texQuadB);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    void desligarTexturas() {
        GL33.glBindSampler(9, 0);
        for (int u = 8; u <= 11; u++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + u);
            GL11.glBindTexture(u <= 9 ? GL30.GL_TEXTURE_2D_ARRAY : GL11.GL_TEXTURE_2D, 0);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    void uniformes(SMBShadowProgramas.Programa p, SMBShadowRetrato r) {
        GL20.glUniform1i(p.local("uNLuzes"), nAtivas);
        GL20.glUniform1i(p.local("uLuzMapas"), 8);
        GL20.glUniform1i(p.local("uLuzBruto"), 9);
        GL20.glUniform1i(p.local("uLuzCorposCamada"), camadas);
        GL20.glUniform1i(p.local("uQuadLuz"), 10);
        GL20.glUniform1i(p.local("uQuadCod"), 11);
        GL20.glUniform2i(p.local("uOrigemQ"), (int) r.origemX(), (int) r.origemY());
        GL20.glUniform3f(p.local("uAmbExt"), ambExt[0], ambExt[1], ambExt[2]);
        GL20.glUniform3f(p.local("uAmbInt"), ambInt[0], ambInt[1], ambInt[2]);
        GL20.glUniform1f(p.local("uLuzForca"), (float) SMBShadowEstado.luzesForca());
        GL20.glUniform1f(p.local("uLuzQueda"), (float) SMBShadowEstado.luzesQueda());
        GL20.glUniform1i(p.local("uLuzSuaveLigado"), SMBShadowEstado.luzesSuave() ? 1 : 0);
        if (nAtivas == 0) {
            return;
        }
        GL20.glUniform4fv(p.local("uLuzPos"), fatia(pos, nAtivas * 4));
        GL20.glUniform4fv(p.local("uLuzCor"), fatia(cor, nAtivas * 4));
        GL20.glUniform4fv(p.local("uLuzDir"), fatia(dir, nAtivas * 4));
        GL20.glUniform4fv(p.local("uLuzSuave"), fatia(suave, nAtivas * 4));
        GL20.glUniform1fv(p.local("uLuzTexel"), fatia(texel, nAtivas));
        try (org.lwjgl.system.MemoryStack pilha = org.lwjgl.system.MemoryStack.stackPush()) {
            java.nio.IntBuffer c = pilha.mallocInt(nAtivas * 2);
            c.put(cod, 0, nAtivas * 2).flip();
            GL20.glUniform2iv(p.local("uLuzCod"), c);
            FloatBuffer mats = pilha.mallocFloat(nAtivas * 16);
            for (int a = 0; a < nAtivas; a++) {
                matriz[a].get(a * 16, mats);
            }
            GL20.glUniformMatrix4fv(p.local("uLuzMat"), false, mats);
        }
    }

    private FloatBuffer fatiaBuf;

    private FloatBuffer fatia(float[] v, int n) {
        if (fatiaBuf == null) {
            fatiaBuf = MemoryUtil.memAllocFloat(VAGAS * 4);
        }
        fatiaBuf.clear();
        fatiaBuf.put(v, 0, n).flip();
        return fatiaBuf;
    }

    private void liberarMapas() {
        if (fbo != 0) {
            GL30.glDeleteFramebuffers(fbo);
            fbo = 0;
        }
        if (fboParadas != 0) {
            GL30.glDeleteFramebuffers(fboParadas);
            fboParadas = 0;
        }
        if (texParadas != 0) {
            GL11.glDeleteTextures(texParadas);
            texParadas = 0;
        }
        java.util.Arrays.fill(paradaValida, false);
        if (texMapas != 0) {
            GL11.glDeleteTextures(texMapas);
            texMapas = 0;
        }
        resolucao = 0;
        camadas = 0;
    }

    void liberar() {
        estatico.liberar();
        liberarMapas();
        if (amostradorBruto != 0) {
            GL33.glDeleteSamplers(amostradorBruto);
            amostradorBruto = 0;
        }
        if (texQuadA != 0) {
            GL11.glDeleteTextures(texQuadA);
            texQuadA = 0;
        }
        if (texQuadB != 0) {
            GL11.glDeleteTextures(texQuadB);
            texQuadB = 0;
        }
        if (quadA != null) {
            MemoryUtil.memFree(quadA);
            quadA = null;
        }
        if (quadB != null) {
            MemoryUtil.memFree(quadB);
            quadB = null;
        }
        if (m16 != null) {
            MemoryUtil.memFree(m16);
            m16 = null;
        }
        if (fatiaBuf != null) {
            MemoryUtil.memFree(fatiaBuf);
            fatiaBuf = null;
        }
        temAmbExt = false;
        temAmbInt = false;
        java.util.Arrays.fill(histExt, 0);
        java.util.Arrays.fill(histInt, 0);
        java.util.Arrays.fill(somaExt, 0.0f);
        java.util.Arrays.fill(somaInt, 0.0f);
        nAmbExt = 0;
        nAmbInt = 0;
        ambNsExt = 0L;
        ambNsInt = 0L;
        java.util.Arrays.fill(kCod, 0f);
        java.util.Arrays.fill(nCal, 0);
        nVagas = 0;
        nAtivas = 0;
        ultimoNs = 0L;
        java.util.Arrays.fill(linhaSuja, false);
        tudoSujo = true;
        SMBShadowLuzes.reenviar();
    }

    int ultimasVagas() {
        return ultimasVagas;
    }
}
