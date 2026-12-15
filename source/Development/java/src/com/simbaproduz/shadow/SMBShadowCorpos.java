package com.simbaproduz.shadow;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelInstanceRenderData;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.ModelSlotRenderData;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.core.sprite.GenericSpriteRenderState;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureDraw;
import zombie.vehicles.BaseVehicle;

final class SMBShadowCorpos {
    static final int ID_BASE = 16385;
    static final int ID_VEICULO = 32768;
    private static final int MASCARA_FLOATS = 12;
    private static final float ALTURA_CORPO = 0.95f;
    private static final float ALTURA_VEICULO = 1.25f;
    private static final float ESCALA_CORPO = 0.45f;
    private static final int PALETA_MAXIMA = 60;

    private final SMBShadowAlvo alvo = new SMBShadowAlvo();
    private static final double MARGEM_TILES = 0.6;
    private final int[] sujo = new int[4];
    private final int[] novo = new int[4];
    private final int[] mudou = new int[4];
    private boolean mudouTudo = true;
    private static final int PALETA_BYTES = PALETA_MAXIMA * 64;
    private int uboPaleta;
    private java.nio.ByteBuffer paletas;
    private int[] entOffset = new int[256];
    private int passoPaleta;
    private SMBShadowProgramas.Programa progBloco;
    private Locais locBloco;
    private boolean sujoValido;
    private long trocasCopiadas = Long.MIN_VALUE;
    private long texelsCopiados;
    private final Matrix4f mapa = new Matrix4f();
    private final Matrix4f objeto = new Matrix4f();
    private final Matrix4f instancia = new Matrix4f();
    private final Matrix4f mvp = new Matrix4f();
    private final Matrix4f base = new Matrix4f();
    private FloatBuffer m16;
    private FloatBuffer mascaraDados;
    private int vboMascara;
    private boolean[] usados = new boolean[256];
    private int nUsados;
    private int fboMascara;
    private int texMascara;
    private int rbMascara;
    private int mascaraW;
    private int mascaraH;
    private boolean mascaraPronta;
    private SMBShadowProgramas.Programa progPele;
    private SMBShadowProgramas.Programa progFixo;
    private Locais locPele;
    private Locais locFixo;
    private int programaAtual;

    private static final class Locais {
        final int programa;
        final int mvp;
        final int paleta;
        final int dados;

        Locais(SMBShadowProgramas.Programa p) {
            programa = p.id;
            mvp = p.local("uMVP");
            paleta = p.local("uPaleta");
            dados = p.local("uDados");
            GL20.glUseProgram(p.id);
            GL20.glUniform1i(p.local("uTextura"), 0);
        }
    }

    private int nEnt;
    private VertexBufferObject[] entVb = new VertexBufferObject[256];
    private FloatBuffer[] entPaleta = new FloatBuffer[256];
    private int[] entMatrizes = new int[256];
    private int[] entTex = new int[256];
    private boolean[] entFixo = new boolean[256];
    private boolean[] entFeito = new boolean[256];
    private float[] entMvp = new float[256 * 16];
    private float[] entModelo = new float[256 * 16];
    private float[] entPos = new float[256 * 2];
    private boolean[] entVeiculo = new boolean[256];
    private int[] entIdVeiculo = new int[256];
    private boolean[] entSel = new boolean[256];
    private int[] entCorpo = new int[256];
    private boolean[] marcado = new boolean[256];
    private float[] distLuz = new float[256];
    private float[] distTmp = new float[256];
    private float[] desenhadosXY = new float[128];
    private int nDesenhados;
    private float limite2 = Float.MAX_VALUE;
    private boolean coletado;
    private boolean paletasSubidas;
    private boolean paletasBloco;
    private float[] entDados = new float[256 * 4];
    private int grupos;
    private float dbgX;
    private float dbgY;
    private float dbgZ;
    private float dbgPx;
    private float dbgPy;
    private double dbgOx;
    private double dbgOy;
    private SMBShadowProgramas.Programa progMascara;
    private int corpos;
    private int veiculos;
    private int instancias;
    private int semPegada;
    private int falhasMalha;
    private int formatoRecusado;
    private static final java.util.Map<VertexBufferObject, Integer> FORMATOS = new java.util.WeakHashMap<>();
    private final zombie.iso.Vector2 escalaUV = new zombie.iso.Vector2();
    private int semRecorte;
    private static java.lang.reflect.Field campoFormato;
    private static boolean campoTentado;

    String texto() {
        return "corpos" + corpos + ":veiculos" + veiculos + ":instancias" + instancias + ":semPegada" + semPegada
                + ":falhasMalha" + falhasMalha + ":formatoRecusado" + formatoRecusado + ":semRecorte" + semRecorte
                + ":grupos" + grupos + ":copiaTexels" + texelsCopiados
                + String.format(java.util.Locale.ROOT, ":corpo0_%.3f_%.3f_%.3f:pegada0_%.3f_%.3f:origem_%.0f_%.0f", dbgX, dbgY, dbgZ, dbgPx, dbgPy, dbgOx, dbgOy);
    }

    long vram() {
        return alvo.bytes() + (long) mascaraW * mascaraH * 4L;
    }

    int textura() {
        return alvo.textura;
    }

    int idTextura() {
        return alvo.id;
    }

    int mascara() {
        return mascaraPronta ? texMascara : 0;
    }

    int coletar(SMBShadowRetrato r) {
        if (coletado) {
            return nEnt;
        }
        coletado = true;
        corpos = 0;
        semRecorte = 0;
        veiculos = 0;
        instancias = 0;
        semPegada = 0;
        nUsados = 0;
        nEnt = 0;
        grupos = 0;
        paletasSubidas = false;
        mascaraPronta = false;
        if (r.nPegadas <= 0 || !(r.estadoCorpos instanceof GenericSpriteRenderState estado) || r.corpoDe < 0
                || r.corpoAte <= r.corpoDe || r.corpoAte > estado.numSprites) {
            return 0;
        }
        if (usados.length < r.nPegadas) {
            usados = new boolean[r.nPegadas * 2];
        }
        java.util.Arrays.fill(usados, 0, r.nPegadas, false);
        TextureDraw[] itens = estado.sprite;
        for (int i = r.corpoDe; i < r.corpoAte; i++) {
            TextureDraw td = itens[i];
            if (td == null || td.type != TextureDraw.Type.DrawModel || !(td.drawer instanceof ModelSlotRenderData s)) {
                continue;
            }
            coletarSlot(s, r);
        }
        return nEnt;
    }

    void soltar() {
        for (int i = 0; i < nEnt; i++) {
            entVb[i] = null;
            entPaleta[i] = null;
        }
        nEnt = 0;
        coletado = false;
        paletasSubidas = false;
    }

    private void prepararProgramas(SMBShadowProgramas programas) {
        if (m16 == null) {
            m16 = MemoryUtil.memAllocFloat(16);
        }
        if (progPele == null) {
            progPele = programas.obter(SMBShadowProgramas.CORPO, SMBShadowProgramas.CORPO);
            progFixo = programas.obter(SMBShadowProgramas.CORPO_FIXO, SMBShadowProgramas.CORPO);
            locPele = new Locais(progPele);
            locFixo = new Locais(progFixo);
        }
    }

    SMBShadowAlvo preparar(SMBShadowRetrato r, SMBShadowAlvo fonte, long trocasFonte, SMBShadowProgramas programas,
            SMBShadowTempoGPU tempo) {
        coletar(r);
        if (nEnt == 0) {
            return null;
        }
        prepararProgramas(programas);
        programaAtual = 0;
        if (tempo != null) {
            tempo.abrir(1);
        }
        abrirCamada(r, fonte, trocasFonte);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        for (int e = 0; e < nEnt; e++) {
            mvp.set(mapa).mul(modeloDe(e));
            mvp.get(entMvp, e * 16);
            entSel[e] = true;
        }
        desenharColetados(programas);
        fecharDesenho();
        if (tempo != null) {
            tempo.fechar();
        }
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("corpos_gl_" + erro);
        }
        return corpos + veiculos > 0 ? alvo : null;
    }

    int desenharLuz(Matrix4f luz, float lx, float ly, float raio, int maximo, float exX, float exY, float exRaio, int exVeiculo,
            SMBShadowProgramas programas, SMBShadowRetrato r) {
        nDesenhados = 0;
        if (nEnt == 0) {
            return 0;
        }
        prepararProgramas(programas);
        programaAtual = 0;
        limite2 = Float.MAX_VALUE;
        float ox = (float) r.origemX();
        float oy = (float) r.origemY();
        float alcance = raio + 1.5f;
        int n = 0;
        if (distLuz.length < nEnt) {
            distLuz = new float[entVb.length];
            distTmp = new float[entVb.length];
        }
        for (int e = 0; e < nEnt; e++) {
            float x = entPos[e * 2] + ox;
            float y = entPos[e * 2 + 1] + oy;
            float dx = x - lx;
            float dy = y - ly;
            float d2 = dx * dx + dy * dy;
            boolean sel = d2 <= alcance * alcance && !foraDaLuz(entVeiculo[e], entIdVeiculo[e], x, y, exX, exY, exRaio, exVeiculo);
            entSel[e] = sel;
            distLuz[e] = d2;
            if (sel) {
                distTmp[n++] = d2;
            }
        }
        if (n == 0) {
            return 0;
        }
        if (maximo > 0) {
            if (marcado.length < usados.length) {
                marcado = new boolean[usados.length];
            }
            int nb = 0;
            for (int e = 0; e < nEnt; e++) {
                int k = entCorpo[e];
                if (entSel[e] && k >= 0 && k < marcado.length && !marcado[k]) {
                    marcado[k] = true;
                    distTmp[nb++] = distLuz[e];
                }
            }
            for (int e = 0; e < nEnt; e++) {
                int k = entCorpo[e];
                if (k >= 0 && k < marcado.length) {
                    marcado[k] = false;
                }
            }
            if (nb > maximo) {
                float limite = SMBShadowGancho.menorPublico(distTmp, nb, maximo - 1);
                limite2 = limite;
                n = 0;
                for (int e = 0; e < nEnt; e++) {
                    if (entSel[e]) {
                        entSel[e] = distLuz[e] <= limite;
                        if (entSel[e]) {
                            n++;
                        }
                    }
                }
            }
        }
        if (marcado.length < usados.length) {
            marcado = new boolean[usados.length];
        }
        for (int e = 0; e < nEnt; e++) {
            int k = entCorpo[e];
            if (entSel[e] && k >= 0 && k < marcado.length && k < r.nPegadas && !marcado[k]) {
                marcado[k] = true;
                if (desenhadosXY.length < (nDesenhados + 1) * 2) {
                    desenhadosXY = java.util.Arrays.copyOf(desenhadosXY, desenhadosXY.length * 2);
                }
                desenhadosXY[nDesenhados * 2] = r.pegadas[k * SMBShadowGancho.PEGADA];
                desenhadosXY[nDesenhados * 2 + 1] = r.pegadas[k * SMBShadowGancho.PEGADA + 1];
                nDesenhados++;
            }
        }
        for (int e = 0; e < nEnt; e++) {
            int k = entCorpo[e];
            if (k >= 0 && k < marcado.length) {
                marcado[k] = false;
            }
        }
        for (int e = 0; e < nEnt; e++) {
            if (entSel[e]) {
                mvp.set(luz).mul(modeloDe(e));
                mvp.get(entMvp, e * 16);
            }
        }
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        desenharColetados(programas);
        fecharDesenho();
        return n;
    }

    static boolean foraDaLuz(boolean veiculo, int idVeiculo, float x, float y, float exX, float exY, float exRaio, int exVeiculo) {
        if (veiculo) {
            return exVeiculo >= 0 && idVeiculo == exVeiculo;
        }
        if (exRaio <= 0.0f) {
            return false;
        }
        float ex = x - exX;
        float ey = y - exY;
        return ex * ex + ey * ey <= exRaio * exRaio;
    }

    void redesenharLuz(SMBShadowProgramas programas) {
        if (nEnt == 0) {
            return;
        }
        prepararProgramas(programas);
        programaAtual = 0;
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        desenharColetados(programas);
        fecharDesenho();
    }

    float[] desenhados() {
        return desenhadosXY;
    }

    int nDesenhados() {
        return nDesenhados;
    }

    float limiteLuz2() {
        return limite2;
    }

    private Matrix4f modeloDe(int e) {
        return instancia.set(entModelo, e * 16);
    }

    private static void fecharDesenho() {
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
        }
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    int usadosNoQuadro() {
        return nUsados;
    }

    private static final java.util.Set<String> MALHAS_AVISADAS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void avisarMalha(String onde, RuntimeException falha) {
        String motivo = onde + ":" + falha.getClass().getSimpleName();
        if (MALHAS_AVISADAS.add(motivo)) {
            System.out.println("[SMB SHADOW] sombra de um corpo ou veiculo pulada (" + motivo + "): " + falha.getMessage());
        }
    }

    void abrirCamada(SMBShadowRetrato r, SMBShadowAlvo fonte, long trocasFonte) {
        if (alvo.fbo == 0 || alvo.largura != fonte.largura || alvo.altura != fonte.altura) {
            alvo.criar(fonte.largura, fonte.altura, false);
            sujoValido = false;
        }
        regiao(r, fonte, novo);
        if (!sujoValido || trocasCopiadas != trocasFonte || SMBShadowEstado.copiaCheia()) {
            alvo.copiarDe(fonte, false);
            texelsCopiados = (long) fonte.largura * fonte.altura;
            mudouTudo = true;
        } else {
            int x0 = Math.min(sujo[0], novo[0]);
            int y0 = Math.min(sujo[1], novo[1]);
            int x1 = Math.max(sujo[2], novo[2]);
            int y1 = Math.max(sujo[3], novo[3]);
            if (x1 > x0 && y1 > y0) {
                alvo.copiarRegiao(fonte, x0, y0, x1, y1);
            }
            mudouTudo = false;
            mudou[0] = Math.max(0, x0);
            mudou[1] = Math.max(0, y0);
            mudou[2] = Math.min(alvo.largura, x1);
            mudou[3] = Math.min(alvo.altura, y1);
            texelsCopiados = (long) Math.max(0, x1 - x0) * Math.max(0, y1 - y0);
            alvo.copiarGeometria(fonte);
        }
        trocasCopiadas = trocasFonte;
        sujo[0] = novo[0];
        sujo[1] = novo[1];
        sujo[2] = novo[2];
        sujo[3] = novo[3];
        sujoValido = true;
        montarMapa(alvo, r);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, alvo.fbo);
        alvo.desenharEmTudo();
        GL11.glViewport(0, 0, alvo.largura, alvo.altura);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColorMask(true, true, true, true);
        SMBShadowMapa.mascaras(false, true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
    }

    boolean mudouTudo() {
        return mudouTudo;
    }

    int[] mudou() {
        return mudou;
    }

    Matrix4f matrizMapa() {
        return mapa;
    }

    SMBShadowAlvo camada() {
        return alvo;
    }

    private static void regiao(SMBShadowRetrato r, SMBShadowAlvo t, int[] saida) {
        double su = t.sx - t.sy;
        double sv = t.sx + t.sy;
        double uMin = Double.MAX_VALUE;
        double vMin = Double.MAX_VALUE;
        double uMax = -Double.MAX_VALUE;
        double vMax = -Double.MAX_VALUE;
        float[] p = r.pegadas;
        for (int k = 0; k < r.nPegadas; k++) {
            int o = k * SMBShadowGancho.PEGADA;
            double h = p[o + 11] > 0.5f ? 1.4 : 1.0;
            for (int c = 0; c < 4; c++) {
                double x = p[o + 3 + c * 2];
                double y = p[o + 4 + c * 2];
                for (int s = 0; s < 2; s++) {
                    double z = p[o + 2] + (s == 0 ? 0.0 : h);
                    double u = (x - y) + z * su;
                    double v = (x + y) + z * sv;
                    uMin = Math.min(uMin, u);
                    uMax = Math.max(uMax, u);
                    vMin = Math.min(vMin, v);
                    vMax = Math.max(vMax, v);
                }
            }
        }
        double m = MARGEM_TILES * 2.0;
        saida[0] = Math.max(0, (int) Math.floor((uMin - m - t.u0) / t.wu * t.largura));
        saida[1] = Math.max(0, (int) Math.floor((vMin - m - t.v0) / t.wv * t.altura));
        saida[2] = Math.min(t.largura, (int) Math.ceil((uMax + m - t.u0) / t.wu * t.largura) + 1);
        saida[3] = Math.min(t.altura, (int) Math.ceil((vMax + m - t.v0) / t.wv * t.altura) + 1);
    }

    private void montarMapa(SMBShadowAlvo t, SMBShadowRetrato r) {
        double gx = t.u0 - (r.origemX() - r.origemY());
        double gy = t.v0 - (r.origemX() + r.origemY());
        double gz = 1.0 / t.wu;
        double gw = 1.0 / t.wv;
        double k = 1.0 / (t.zMax - t.zMin);
        double su = (t.sx - t.sy) / SMBShadowConta.ANDAR;
        double sv = (t.sx + t.sy) / SMBShadowConta.ANDAR;
        double a = SMBShadowConta.ALTURA_CAMERA;
        float a0 = (float) (-2.0 * gz);
        float a1 = (float) (2.0 * gz * su);
        float a2 = (float) (2.0 * gz);
        float a3 = (float) (2.0 * gz * (a * su - gx) - 1.0);
        float b0 = (float) (-2.0 * gw);
        float b1 = (float) (2.0 * gw * sv);
        float b2 = (float) (-2.0 * gw);
        float b3 = (float) (2.0 * gw * (a * sv - gy) - 1.0);
        float c1 = (float) (-2.0 * k / SMBShadowConta.ANDAR);
        float c3 = (float) (2.0 * k * (t.zMax - a / SMBShadowConta.ANDAR) - 1.0);
        mapa.set(a0, b0, 0f, 0f, a1, b1, c1, 0f, a2, b2, 0f, 0f, a3, b3, c3, 1f);
    }

    private int pegada(SMBShadowRetrato r, float x, float y, boolean veiculo) {
        float[] p = r.pegadas;
        for (int k = 0; k < r.nPegadas; k++) {
            int o = k * SMBShadowGancho.PEGADA;
            if (!usados[k] && Math.abs(p[o] - x) < 0.002f && Math.abs(p[o + 1] - y) < 0.002f && (p[o + 11] > 0.5f) == veiculo) {
                return k;
            }
        }
        return -1;
    }

    private static int indiceCorpo(ModelSlotRenderData slot, java.util.List<ModelInstanceRenderData> lista) {
        ModelInstance raiz = slot.modelSlot == null ? null : slot.modelSlot.model;
        if (raiz == null) {
            return -1;
        }
        int anterior = -1;
        for (int i = 0; i < lista.size(); i++) {
            ModelInstanceRenderData d = lista.get(i);
            if (d == null || d.modelInstance == null || d.model == null) {
                continue;
            }
            if (d.modelInstance == raiz) {
                return i;
            }
            if (anterior < 0 && d.model == raiz.model && d.modelInstance.parent == null) {
                anterior = i;
            }
        }
        return anterior;
    }

    private static boolean texturaPronta(Texture tex) {
        return tex != null && tex.isReady() && !tex.isDestroyed() && tex.getID() > 0;
    }

    private static Texture peleBase(String nome, int flags) {
        Texture tex = Texture.getSharedTexture("media/textures/Body/" + nome + ".png", flags);
        return texturaPronta(tex) ? tex : null;
    }

    private static Texture peleDoZumbi(IsoZombie zumbi, ModelInstanceRenderData d) {
        String malha = d.model.mesh.getPath().getPath();
        String prefixo = null;
        if ("skinned/femalebody".equalsIgnoreCase(malha)) {
            prefixo = "F_ZedBody";
        } else if ("skinned/malebody".equalsIgnoreCase(malha)) {
            prefixo = "M_ZedBody";
        }
        int flags = ModelManager.instance.getTextureFlags();

        if (prefixo != null) {
            Texture base = peleBase(prefixo + "01_level1", flags);
            return base != null ? base : peleBase(prefixo + "02_level1", flags);
        }
        String pele = zumbi.getHumanVisual().getSkinTexture();
        if (pele != null && !pele.isBlank()) {
            Texture base = peleBase(pele, flags);
            if (base != null) {
                return base;
            }
        }
        return texturaPronta(d.model.tex) ? d.model.tex : null;
    }

    private void coletarSlot(ModelSlotRenderData s, SMBShadowRetrato r) {
        if (s.object == null) {
            return;
        }
        boolean veiculo = s.object instanceof BaseVehicle;
        if (!veiculo && (s.character == null || s.inVehicle)) {
            return;
        }
        if (s.alpha < 0.01f) {
            return;
        }
        int k = pegada(r, s.x, s.y, veiculo);
        if (k < 0) {
            semPegada++;
            return;
        }
        java.util.List<ModelInstanceRenderData> lista;
        if (veiculo) {
            lista = s.modelData;
        } else {
            if (!s.canRender()) {
                return;
            }
            lista = s.getModelData();
        }
        int inicio = 0;
        int n = lista.size();
        IsoZombie zumbi = s.character instanceof IsoZombie z ? z : null;
        boolean soCorpo = !veiculo && !r.zumbisCompletos && zumbi != null;
        if (soCorpo) {
            inicio = indiceCorpo(s, lista);
            if (inicio < 0) {
                return;
            }
            n = inicio + 1;
        }
        float ox = (float) (s.x - r.origemX());
        float oy = (float) (s.y - r.origemY());
        float oz = s.z * (float) SMBShadowConta.ANDAR;
        if (veiculo) {
            objeto.translation(-ox, oz, -oy).scale(-1.0f, 1.0f, 1.0f).rotate((float) Math.PI, 0.0f, 1.0f, 0.0f)
                    .translate(0.0f, s.centerOfMassY, 0.0f);
        } else {
            objeto.translation(-ox, oz, -oy).scale(-1.5f, 1.5f, 1.5f).rotate(s.animPlayerAngle + (float) Math.PI, 0.0f, 1.0f, 0.0f)
                    .translate(0.0f, -0.48f, 0.0f);
        }
        base.set(objeto);
        if (!veiculo) {
            base.scale(s.finalScale);
        }
        float id = (float) ((ID_BASE + k) / 65535.0);
        float alfa = Math.min(1.0f, s.alpha);
        int coletou = 0;
        for (int i = inicio; i < n; i++) {
            ModelInstanceRenderData d = lista.get(i);
            if (d == null || d.modelInstance == null || d.model == null) {
                continue;
            }
            ModelMesh malha = d.model.mesh;
            if (malha == null || !malha.isReady() || malha.vb == null) {
                continue;
            }
            boolean fixo = d.model.isStatic;
            if (!fixo && d.matrixPalette == null) {
                continue;
            }
            VertexBufferObject vb = malha.vb;
            int formato = formato(vb, fixo);
            if (formato == 0) {
                formatoRecusado++;
                continue;
            }
            int matrizes = fixo ? 0 : Math.min(PALETA_MAXIMA, d.matrixPalette.limit() / 16);
            if (!fixo && matrizes <= 0) {
                continue;
            }
            Texture tex = null;
            if (!veiculo && formato == 1) {
                if (soCorpo) {
                    tex = peleDoZumbi(zumbi, d);
                    if (tex == null) {
                        semRecorte++;
                        continue;
                    }
                } else if (SMBShadowEstado.recorte()) {
                    tex = d.tex != null ? d.tex : d.model.tex;
                }
            }
            if (nEnt == entVb.length) {
                crescer();
            }
            int e = nEnt;
            if (veiculo) {
                base.mul(d.xfrm, mvp);
            } else if (fixo) {
                base.mul(instancia.set(d.xfrm).transpose(), mvp);
            } else {
                mvp.set(base);
            }
            mvp.get(entModelo, e * 16);
            entPos[e * 2] = ox;
            entPos[e * 2 + 1] = oy;
            entVeiculo[e] = veiculo;
            entIdVeiculo[e] = veiculo ? ((BaseVehicle) s.object).vehicleId : -1;
            entCorpo[e] = k;
            int idTex = tex == null ? 0 : tex.getID();
            int o = e * 4;
            entDados[o] = alfa;
            entDados[o + 1] = id;
            if (idTex != 0) {
                tex.getUVScale(escalaUV);
                entDados[o + 2] = Math.max(1.0e-6f, escalaUV.x);
                entDados[o + 3] = escalaUV.y;
            } else {
                entDados[o + 2] = 0.0f;
                entDados[o + 3] = 0.0f;
                if (!veiculo && !soCorpo) {
                    semRecorte++;
                }
            }
            entVb[e] = vb;
            entPaleta[e] = fixo ? null : d.matrixPalette;
            entMatrizes[e] = matrizes;
            entTex[e] = idTex;
            entFixo[e] = fixo;
            entFeito[e] = false;
            nEnt++;
            coletou++;
        }
        if (coletou > 0 && !veiculo && corpos == 0) {
            dbgX = s.x;
            dbgY = s.y;
            dbgZ = s.z;
            dbgPx = r.pegadas[k * SMBShadowGancho.PEGADA];
            dbgPy = r.pegadas[k * SMBShadowGancho.PEGADA + 1];
            dbgOx = r.origemX();
            dbgOy = r.origemY();
        }
        if (coletou > 0) {
            instancias += coletou;
            usados[k] = true;
            nUsados++;
            if (veiculo) {
                veiculos++;
            } else {
                corpos++;
            }
        }
    }

    private void crescer() {
        int n = entVb.length * 2;
        entVb = java.util.Arrays.copyOf(entVb, n);
        entPaleta = java.util.Arrays.copyOf(entPaleta, n);
        entMatrizes = java.util.Arrays.copyOf(entMatrizes, n);
        entTex = java.util.Arrays.copyOf(entTex, n);
        entFixo = java.util.Arrays.copyOf(entFixo, n);
        entFeito = java.util.Arrays.copyOf(entFeito, n);
        entMvp = java.util.Arrays.copyOf(entMvp, n * 16);
        entModelo = java.util.Arrays.copyOf(entModelo, n * 16);
        entPos = java.util.Arrays.copyOf(entPos, n * 2);
        entVeiculo = java.util.Arrays.copyOf(entVeiculo, n);
        entIdVeiculo = java.util.Arrays.copyOf(entIdVeiculo, n);
        entSel = java.util.Arrays.copyOf(entSel, n);
        entCorpo = java.util.Arrays.copyOf(entCorpo, n);
        entOffset = java.util.Arrays.copyOf(entOffset, n);
        entDados = java.util.Arrays.copyOf(entDados, n * 4);
    }

    private boolean subirPaletas() {
        if (uboPaleta == 0) {
            uboPaleta = GL15.glGenBuffers();
            int alinhamento = Math.max(16, GL11.glGetInteger(GL31.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT));
            passoPaleta = (PALETA_BYTES + alinhamento - 1) / alinhamento * alinhamento;
        }
        int total = 0;
        for (int e = 0; e < nEnt; e++) {
            if (entFixo[e]) {
                entOffset[e] = -1;
                continue;
            }
            entOffset[e] = total;
            total += passoPaleta;
        }
        if (total == 0) {
            return false;
        }
        if (paletas == null || paletas.capacity() < total) {
            if (paletas != null) {
                MemoryUtil.memFree(paletas);
            }
            paletas = MemoryUtil.memAlloc(Math.max(total, passoPaleta * 64));
        }
        long base = MemoryUtil.memAddress0(paletas);
        for (int e = 0; e < nEnt; e++) {
            if (entOffset[e] >= 0) {
                MemoryUtil.memCopy(MemoryUtil.memAddress0(entPaleta[e]), base + entOffset[e], (long) entMatrizes[e] * 64L);
            }
        }
        paletas.position(0);
        paletas.limit(total);
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, uboPaleta);
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, (long) paletas.capacity(), GL15.GL_STREAM_DRAW);
        GL15.glBufferSubData(GL31.GL_UNIFORM_BUFFER, 0L, paletas);
        paletas.clear();
        return true;
    }

    private void desenharColetados(SMBShadowProgramas programas) {
        int texAtual = -1;
        boolean bloco = SMBShadowEstado.paletaBloco();
        if (bloco) {
            if (progBloco == null) {
                progBloco = programas.obter(SMBShadowProgramas.CORPO_BLOCO, SMBShadowProgramas.CORPO);
                locBloco = new Locais(progBloco);
                int indice = GL31.glGetUniformBlockIndex(progBloco.id, "SMBShadowPaleta");
                if (indice != GL31.GL_INVALID_INDEX) {
                    GL31.glUniformBlockBinding(progBloco.id, indice, 0);
                }
            }
            if (!paletasSubidas) {
                paletasBloco = subirPaletas();
                paletasSubidas = true;
            } else if (paletasBloco) {
                GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, uboPaleta);
            }
            bloco = paletasBloco;
        }
        boolean desenhar = SMBShadowEstado.corposDesenhar();
        for (int i = 0; i < nEnt; i++) {
            entFeito[i] = !entSel[i];
        }
        for (int i = 0; i < nEnt; i++) {
            if (entFeito[i]) {
                continue;
            }
            VertexBufferObject vb = entVb[i];
            Locais l = entFixo[i] ? locFixo : bloco ? locBloco : locPele;
            if (programaAtual != l.programa) {
                programaAtual = l.programa;
                GL20.glUseProgram(programaAtual);
            }
            for (int a = 0; a < SMBShadowGLState.ATRIBUTOS; a++) {
                GL20.glDisableVertexAttribArray(a);
            }
            boolean pronto;
            try {
                vb.BeginDraw(null);
                pronto = true;
            } catch (RuntimeException falha) {
                falhasMalha++;
                avisarMalha("inicio_do_desenho", falha);
                pronto = false;
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            grupos++;
            for (int j = i; j < nEnt; j++) {
                if (entFeito[j] || entVb[j] != vb) {
                    continue;
                }
                entFeito[j] = true;
                if (!pronto) {
                    continue;
                }
                m16.put(0, entMvp, j * 16, 16);
                GL20.glUniformMatrix4fv(l.mvp, false, m16);
                int o = j * 4;
                GL20.glUniform4f(l.dados, entDados[o], entDados[o + 1], entDados[o + 2], entDados[o + 3]);
                if (!entFixo[j]) {
                    if (bloco) {
                        GL30.glBindBufferRange(GL31.GL_UNIFORM_BUFFER, 0, uboPaleta, entOffset[j], PALETA_BYTES);
                    } else {
                        GL20.nglUniformMatrix4fv(l.paleta, entMatrizes[j], false, MemoryUtil.memAddress0(entPaleta[j]));
                    }
                }
                if (entTex[j] != 0 && entTex[j] != texAtual) {
                    texAtual = entTex[j];
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, texAtual);
                }
                if (!desenhar) {
                    continue;
                }
                try {
                    vb.PushDrawCall();
                } catch (RuntimeException falha) {
                    falhasMalha++;
                    avisarMalha("chamada_de_desenho", falha);
                }
            }
        }
        if (bloco) {
            GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, 0, 0);
            GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, 0);
        }
    }

    private static int formato(VertexBufferObject vb, boolean fixo) {
        Integer conhecido = FORMATOS.get(vb);
        if (conhecido != null) {
            return conhecido;
        }
        int codigo = 0;
        try {
            if (!campoTentado) {
                campoTentado = true;
                java.lang.reflect.Field f = VertexBufferObject.class.getDeclaredField("vertexFormat");
                f.setAccessible(true);
                campoFormato = f;
            }
            if (campoFormato != null && campoFormato.get(vb) instanceof VertexBufferObject.VertexFormat f) {
                boolean posicao = f.indexOf(VertexBufferObject.VertexType.VertexArray) == 0;
                boolean ossos = fixo || (f.indexOf(VertexBufferObject.VertexType.BlendWeightArray) == 2
                        && f.indexOf(VertexBufferObject.VertexType.BlendIndexArray) == 3);
                boolean uv = f.indexOf(VertexBufferObject.VertexType.TextureCoordArray) == (fixo ? 2 : 4);
                codigo = posicao && ossos ? (uv ? 1 : 2) : 0;
            }
        } catch (ReflectiveOperationException | RuntimeException falha) {
            codigo = 0;
        }
        FORMATOS.put(vb, codigo);
        return codigo;
    }

    void desenharMascara(SMBShadowRetrato r, int[] vista, int texProfundidade, SMBShadowProgramas programas) {
        mascaraPronta = false;
        if (nUsados == 0) {
            return;
        }
        int w = vista[2];
        int h = vista[3];
        if (fboMascara == 0 || w != mascaraW || h != mascaraH) {
            criarMascara(w, h);
        }
        if (progMascara == null) {
            progMascara = programas.obter(SMBShadowProgramas.MASCARA, SMBShadowProgramas.MASCARA);
        }
        int n = 0;
        if (mascaraDados == null || mascaraDados.capacity() < r.nPegadas * MASCARA_FLOATS) {
            if (mascaraDados != null) {
                MemoryUtil.memFree(mascaraDados);
            }
            mascaraDados = MemoryUtil.memAllocFloat(Math.max(64, r.nPegadas * 2) * MASCARA_FLOATS);
        }
        FloatBuffer f = mascaraDados;
        f.clear();
        float ox = (float) r.origemX();
        float oy = (float) r.origemY();
        float[] p = r.pegadas;
        for (int k = 0; k < r.nPegadas; k++) {
            if (!usados[k]) {
                continue;
            }
            int o = k * SMBShadowGancho.PEGADA;
            boolean veiculo = p[o + 11] > 0.5f;
            for (int c = 0; c < 4; c++) {
                f.put(p[o + 3 + c * 2] - ox).put(p[o + 4 + c * 2] - oy);
            }
            f.put(p[o + 2]).put(veiculo ? ALTURA_VEICULO : ALTURA_CORPO).put((float) ((ID_BASE + k + (veiculo ? ID_VEICULO : 0)) / 65535.0))
                    .put(veiculo ? 1.0f : ESCALA_CORPO);
            n++;
        }
        f.flip();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboMascara);
        GL11.glViewport(0, 0, w, h);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(true);
        GL11.glClearDepth(1.0);
        GL11.glClearColor(0f, 0f, 0f, 0f);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        SMBShadowProgramas.Programa prog = progMascara;
        GL20.glUseProgram(prog.id);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texProfundidade);
        GL20.glUniform1i(prog.local("uProf"), 0);
        GL20.glUniform4f(prog.local("uVista"), 0f, 0f, w, h);
        GL20.glUniform1f(prog.local("uZoom"), (float) r.zoom);
        GL20.glUniform2f(prog.local("uOff"), (float) r.offXRelativo(), (float) r.offYRelativo());
        GL20.glUniform2f(prog.local("uTremor"), r.corrigirTremor ? (float) r.tremorX : 0f, r.corrigirTremor ? (float) r.tremorY : 0f);
        GL20.glUniform1f(prog.local("uS"), (float) SMBShadowConta.S);
        if (vboMascara == 0) {
            vboMascara = GL15.glGenBuffers();
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboMascara);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) f.capacity() * 4L, GL15.GL_STREAM_DRAW);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, f);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        int passo = MASCARA_FLOATS * 4;
        for (int i = 0; i < 3; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 1);
        }
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, passo, 0L);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, passo, 16L);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, passo, 32L);
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLE_STRIP, 0, 4, n);
        for (int i = 0; i < 3; i++) {
            GL33.glVertexAttribDivisor(i, 0);
            GL20.glDisableVertexAttribArray(i);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("mascara_corpos_gl_" + erro);
        }
        mascaraPronta = true;
    }

    private void criarMascara(int w, int h) {
        liberarMascara();
        mascaraW = w;
        mascaraH = h;
        texMascara = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texMascara);
        GL15.glBindBuffer(org.lwjgl.opengl.GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R16, w, h, 0, GL11.GL_RED, GL11.GL_UNSIGNED_SHORT, (java.nio.ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        rbMascara = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, rbMascara);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL14.GL_DEPTH_COMPONENT16, w, h);
        fboMascara = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboMascara);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texMascara, 0);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, rbMascara);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer b = pilha.mallocInt(1);
            b.put(0, GL30.GL_COLOR_ATTACHMENT0);
            GL20.glDrawBuffers(b);
        }
        GL11.glReadBuffer(GL11.GL_NONE);
        int estado = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (estado != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("mascara_fbo_incompleto_" + Integer.toHexString(estado));
        }
    }

    private void liberarMascara() {
        if (fboMascara != 0) {
            GL30.glDeleteFramebuffers(fboMascara);
            fboMascara = 0;
        }
        if (texMascara != 0) {
            GL11.glDeleteTextures(texMascara);
            texMascara = 0;
        }
        if (rbMascara != 0) {
            GL30.glDeleteRenderbuffers(rbMascara);
            rbMascara = 0;
        }
        mascaraW = 0;
        mascaraH = 0;
    }

    void soltarCamada() {
        alvo.liberar();
        sujoValido = false;
        trocasCopiadas = Long.MIN_VALUE;
        mudouTudo = true;
    }

    void liberar() {
        soltar();
        alvo.liberar();
        sujoValido = false;
        trocasCopiadas = Long.MIN_VALUE;
        liberarMascara();
        if (vboMascara != 0) {
            GL15.glDeleteBuffers(vboMascara);
            vboMascara = 0;
        }
        if (m16 != null) {
            MemoryUtil.memFree(m16);
            m16 = null;
        }
        if (mascaraDados != null) {
            MemoryUtil.memFree(mascaraDados);
            mascaraDados = null;
        }
        progPele = null;
        progFixo = null;
        locPele = null;
        locFixo = null;
        progBloco = null;
        locBloco = null;
        if (uboPaleta != 0) {
            GL15.glDeleteBuffers(uboPaleta);
            uboPaleta = 0;
        }
        if (paletas != null) {
            MemoryUtil.memFree(paletas);
            paletas = null;
        }
        mudouTudo = true;
        progMascara = null;
        mascaraPronta = false;
    }
}
