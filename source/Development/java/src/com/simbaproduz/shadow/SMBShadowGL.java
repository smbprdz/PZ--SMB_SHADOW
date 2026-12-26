package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.concurrent.locks.LockSupport;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryStack;
import zombie.core.Core;
import zombie.core.SpriteRenderer;
import zombie.core.opengl.GLStateRenderThread;
import zombie.core.opengl.RenderThread;
import zombie.core.textures.TextureFBO;

final class SMBShadowGL {
    private static final SMBShadowGL INSTANCIA = new SMBShadowGL();

    private final SMBShadowProgramas programas = new SMBShadowProgramas();
    private final SMBShadowMapa mapa = new SMBShadowMapa();
    private final SMBShadowCopa copa = new SMBShadowCopa();
    private final SMBShadowCorpos corpos = new SMBShadowCorpos();
    private final SMBShadowGrosso grosso = new SMBShadowGrosso();
    private final SMBShadowLuzesGL luzes = new SMBShadowLuzesGL();
    private long luzesOciosas;
    private long ceuOcioso;
    private long ceuSolto;
    private boolean comLuzes;
    private boolean mascaraCorpos;
    private SMBShadowAlvo fonte;
    private SMBShadowAlvo fonteVeu;
    private boolean fonteDinamica;
    private final SMBShadowGLState estado = new SMBShadowGLState();
    private final SMBShadowTempoGPU tempo = new SMBShadowTempoGPU();
    private static final double RAMPA_DENTRO_S = 0.4;
    private static final int UNIDADE_DENTRO = 12;
    private static final int UNIDADE_ANTERIOR = 13;
    private static final double MISTURA_S = 0.45;
    private static final double MISTURA_MIN_S = 0.06;
    private long geracaoPendente = Long.MIN_VALUE;
    private long ultimaTroca;
    private double misturaDur = MISTURA_S;
    private final SMBShadowAlvo anterior = new SMBShadowAlvo();
    private long misturaInicio;
    private boolean misturando;
    private long misturas;
    private double rampaDentro;
    private long rampaNano;
    private boolean dentroAnterior;
    private int vaosAnteriores = -1;
    private int quadradosAnteriores = -1;
    private static final int VARIANTE_LUZES = 1;
    private static final int VARIANTE_DENTRO = 2;
    private static final int VARIANTE_DEPURACAO = 4;
    private static final int VARIANTE_CAMINHO = 8;
    private static final int VARIANTE_LEVE = 16;
    private static final int VARIANTE_HELI = 32;
    private final SMBShadowProgramas.Programa[] variantes = new SMBShadowProgramas.Programa[64];
    static final int UNICO = VARIANTE_LUZES | VARIANTE_DENTRO | VARIANTE_HELI;
    static final int BASE = 0;
    static final int SO_DENTRO = VARIANTE_DENTRO;
    static final int[] VARIANTES_DA_CARGA = {BASE, SO_DENTRO, UNICO};
    static final String[][] PROGRAMAS_DA_CARGA = {
        {SMBShadowProgramas.TELA, SMBShadowProgramas.GROSSO1}, {SMBShadowProgramas.TELA, SMBShadowProgramas.GROSSO2},
        {SMBShadowProgramas.ARVORE, SMBShadowProgramas.ARVORE}, {SMBShadowProgramas.CORPO, SMBShadowProgramas.CORPO},
        {SMBShadowProgramas.CORPO_FIXO, SMBShadowProgramas.CORPO}, {SMBShadowProgramas.CORPO_BLOCO, SMBShadowProgramas.CORPO},
        {SMBShadowProgramas.MASCARA, SMBShadowProgramas.MASCARA}, {SMBShadowProgramas.PLANO, SMBShadowProgramas.PLANO},
        {SMBShadowProgramas.RELEVO, SMBShadowProgramas.RELEVO}};
    static final int PASSOS_DA_CARGA = VARIANTES_DA_CARGA.length + PROGRAMAS_DA_CARGA.length + 1;
    private static final long ESPERA_SOLO_NS = 30_000_000_000L;
    private static final long ESPERA_MULTIPLAYER_NS = 20_000_000_000L;
    private boolean semGatherVisto;
    private int amostradorBruto;
    private int vboTela;
    private int fboCopia;
    private int texCopia;
    private int copiaLargura;
    private int copiaAltura;
    private int copiaFormato;
    private static final int COPIA_IMAGEM = 1;
    private static final int COPIA_BLIT = 2;
    private static final int COPIA_TEXTURA = 3;
    private int copiaModo;
    private int anexoFbo = -1;
    private int anexoTipo;
    private int anexoNome;
    private int anexoFormato;
    private boolean conferido;

    private SMBShadowGL() {
    }

    static SMBShadowGL instancia() {
        return INSTANCIA;
    }

    static int bits(int modo, int receber, boolean leve, boolean luzes, boolean dentro, boolean heli) {
        if (modo == SMBShadowEstado.MODO_CAMINHO) {
            return VARIANTE_CAMINHO;
        }
        boolean depuracao = receber == 2 || modo == SMBShadowEstado.MODO_GRADE || modo == SMBShadowEstado.MODO_PROFUNDIDADE
                || modo == SMBShadowEstado.MODO_MAPA || modo == SMBShadowEstado.MODO_MASCARA;
        int detalhe = depuracao ? VARIANTE_DEPURACAO : leve ? VARIANTE_LEVE : 0;
        return (luzes ? VARIANTE_LUZES : 0) | (dentro ? VARIANTE_DENTRO : 0) | detalhe | (heli ? VARIANTE_HELI : 0);
    }

    static int programaDe(int bits) {
        return bits == BASE || bits == SO_DENTRO ? bits : (bits & ~UNICO) == 0 ? UNICO : bits;
    }

    static void desligarNoUnico(SMBShadowProgramas.Programa p, boolean luzes, boolean dentro, boolean heli) {
        if (!luzes) {
            GL20.glUniform1i(p.local("uNLuzes"), 0);
            GL20.glUniform1i(p.local("uLuzMapas"), 8);
            GL20.glUniform1i(p.local("uLuzBruto"), 9);
            GL20.glUniform1i(p.local("uQuadLuz"), 10);
            GL20.glUniform1i(p.local("uQuadCod"), 11);
        }
        if (!dentro) {
            GL20.glUniform4f(p.local("uDentro"), 0f, 0f, 0f, 0f);
            GL20.glUniform1i(p.local("uDentroMascara"), UNIDADE_DENTRO);
        }
        if (!heli) {
            GL20.glUniform4f(p.local("uHeliPos"), 0f, 0f, -1.0e30f, 0f);
        }
    }

    static boolean pedirMontagem() {
        try {
            SMBShadowProgramas.pedirCarga();
            for (int i = 0; i < PASSOS_DA_CARGA; i++) {
                int passo = i;
                RenderThread.queueInvokeOnRenderContext(() -> INSTANCIA.passoDaCarga(passo));
            }
            return true;
        } catch (RuntimeException | LinkageError erro) {
            System.out.println("[SMB SHADOW] montagem dos programas na carga indisponivel: " + erro);
            return false;
        }
    }

    static boolean esperarMontagem(boolean multiplayer) {
        long inicio = System.nanoTime();
        long limite = inicio + (multiplayer ? ESPERA_MULTIPLAYER_NS : ESPERA_SOLO_NS);
        while (SMBShadowProgramas.cargaPendente() && System.nanoTime() < limite) {
            SpriteRenderer.instance.notifyRenderStateQueue();
            LockSupport.parkNanos(2_000_000L);
        }
        SMBShadowProgramas.entradaNoMundo((System.nanoTime() - inicio) / 1.0e6, multiplayer);
        return !SMBShadowProgramas.cargaPendente();
    }

    private void passoDaCarga(int i) {
        SMBShadowProgramas.abrirPasso(i == 0);
        try {
            if (GL.getCapabilities().OpenGL33) {
                montarPasso(i);
            }
        } catch (RuntimeException | LinkageError erro) {
            SMBShadowProgramas.falhaNaCarga(erro);
        } finally {
            SMBShadowProgramas.fecharPasso(i == PASSOS_DA_CARGA - 1);
        }
    }

    void montarPasso(int i) {
        int v = VARIANTES_DA_CARGA.length;
        if (i < v) {
            variante(VARIANTES_DA_CARGA[i]);
        } else if (i < v + PROGRAMAS_DA_CARGA.length) {
            programas.obter(PROGRAMAS_DA_CARGA[i - v][0], PROGRAMAS_DA_CARGA[i - v][1]);
        } else {
            SMBShadowFoto.montar();
        }
    }

    String desenhar(SMBShadowRetrato r) {
        if (!conferido) {
            if (!GL.getCapabilities().OpenGL33) {
                throw new IllegalStateException("requer_opengl_33");
            }
            conferido = true;
        }
        if (SMBShadowEstado.shaderTeste()) {
            SMBShadowEstado.shaderTeste(false);
            throw new IllegalStateException("shader_compile_SMB_SHADOW_Resolver:teste_forcado_pela_sonda");
        }
        if (semGatherVisto != SMBShadowEstado.semGatherTeste()) {
            semGatherVisto = SMBShadowEstado.semGatherTeste();
            java.util.Arrays.fill(variantes, null);
        }
        for (int i = 0; i < 8 && GL11.glGetError() != GL11.GL_NO_ERROR; i++) {
            SMBShadowEstado.errosAnteriores.incrementAndGet();
        }
        TextureFBO mundo = Core.getInstance().getOffscreenBuffer(r.jogador);
        if (mundo == null) {
            return "sem_fbo_do_mundo";
        }
        int idMundo = mundo.getBufferId();
        int escrita = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int leitura = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        if (idMundo == 0 || escrita != idMundo || leitura != idMundo || TextureFBO.lastID != idMundo) {
            return "fbo_diferente";
        }
        boolean medir = SMBShadowMedidor.ligado();
        if (medir) {
            tempo.comecarQuadro();
        }
        estado.capturar(idMundo);
        try {
            int[] vista = estado.vista();
            if (vista[2] <= 0 || vista[3] <= 0) {
                return "vista_invalida";
            }
            StringBuilder medidas = r.medir ? new StringBuilder(1024) : null;
            if (medidas != null) {
                medirAmbiente(medidas, estado, idMundo, r);
            }
            boolean modoSombra = SMBShadowEstado.comSombra(r.modo);
            boolean querMapa = modoSombra && r.luzAtiva != 0 && r.forca > 0.02 && r.cena != null;
            soltarCeuOcioso(querMapa);
            fonte = null;
            fonteVeu = null;
            fonteDinamica = false;
            comLuzes = false;
            mascaraCorpos = false;
            if (querMapa) {
                long t0 = System.nanoTime();
                mapa.preparar(r, programas, medir ? tempo : null);
                guardarAnterior();
                copa.preparar(r, mapa, programas, medir ? tempo : null);
                confirmarMistura();
                if (medir) {
                    SMBShadowMedidor.somar(SMBShadowMedidor.MAPA_CPU, (System.nanoTime() - t0) / 1000.0);
                }
                SMBShadowAlvo t = copa.frente();
                if (t != null) {
                    fonte = t;
                    fonteVeu = t;
                    if (SMBShadowEstado.corpos() | SMBShadowEstado.veiculos()) {
                        long c0 = System.nanoTime();
                        SMBShadowAlvo d = corpos.preparar(r, t, copa.trocas(), programas, medir ? tempo : null);
                        if (medir) {
                            SMBShadowMedidor.somar(SMBShadowMedidor.CORPOS, (System.nanoTime() - c0) / 1000.0);
                        }
                        if (d != null) {
                            fonte = d;
                            fonteDinamica = true;
                        }
                    }
                    if (medir) {
                        tempo.abrir(6);
                    }
                    prepararGrosso(r);
                    if (medir) {
                        tempo.fechar();
                    }
                }
                if (medidas != null) {
                    medidas.append(String.format(Locale.ROOT, ",mapaMs=%.3f", (System.nanoTime() - t0) / 1.0e6));
                }
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, idMundo);
                GL11.glViewport(vista[0], vista[1], vista[2], vista[3]);
                SMBShadowEstado.camadas(copa.texto() + ":" + corpos.texto() + ":dinamica" + fonteDinamica + ":bloco" + grosso.bloco() + ":grossoCelulas" + grosso.celulasRefeitas());
            }
            if (modoSombra && r.luzesArmadas) {
                luzesOciosas = 0L;
                long l0 = medir ? System.nanoTime() : 0L;
                luzes.aplicarRegistros(r);
                if (r.nLuzes > 0 && SMBShadowEstado.corpos() | SMBShadowEstado.veiculos()) {
                    luzes.preparar(r, corpos, programas, medir ? tempo : null);
                } else {
                    luzes.apagar();
                }
                comLuzes = luzes.ativas() > 0;
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, idMundo);
                GL11.glViewport(vista[0], vista[1], vista[2], vista[3]);
                if (medir) {
                    SMBShadowMedidor.somar(SMBShadowMedidor.LUZES_CPU, (System.nanoTime() - l0) / 1000.0);
                    SMBShadowEstado.luzesInfo(luzes.texto());
                }
            } else {
                SMBShadowEstado.luzesInfo("");
                long agora = System.nanoTime();
                if (luzesOciosas == 0L) {
                    luzesOciosas = agora;
                } else if (agora - luzesOciosas > 30_000_000_000L && luzes.temRecursos()) {
                    luzes.liberar();
                }
            }
            boolean resolver = r.modo != SMBShadowEstado.MODO_SOMBRA || (querMapa && fonte != null) || comLuzes;
            if (!resolver && medidas == null) {
                return "sem_luz";
            }
            if (medir) {
                tempo.abrir(2);
            }
            copiarProfundidade(vista, idMundo, medidas);
            if (medir) {
                tempo.fechar();
            }
            if (medidas != null) {
                medirReferencias(medidas, vista, idMundo, r);
            }
            if (fonteDinamica || (comLuzes && corpos.usadosNoQuadro() > 0)) {
                if (medir) {
                    tempo.abrir(5);
                }
                corpos.desenharMascara(r, vista, texCopia, programas);
                mascaraCorpos = corpos.mascara() != 0;
                if (medir) {
                    tempo.fechar();
                }
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, idMundo);
                GL11.glViewport(vista[0], vista[1], vista[2], vista[3]);
            }
            if (resolver) {
                if (medir) {
                    tempo.abrir(misturando && SMBShadowEstado.misturaTempo() ? 8 : 3);
                }
                resolver(r, vista, estado);
                if (medir) {
                    tempo.fechar();
                    SMBShadowMedidor.resolver(1, 2);
                    SMBShadowMedidor.vram(vram());
                    SMBShadowMedidor.vramPartes(String.format(Locale.ROOT, "copia%.1f:mapaSol%.1f:anterior%.1f:misturas%d:copa%.1f:corpos%.1f:grosso%.1f:", copiaLargura * (long) copiaAltura * 4L / 1048576.0,
                            mapa.vram() / 1048576.0, anterior.bytes() / 1048576.0, misturas, copa.vram() / 1048576.0, corpos.vram() / 1048576.0, grosso.vram() / 1048576.0) + luzes.vramTexto() + ":ceuSolto" + ceuSolto);
                }
                SMBShadowLeitura.ler(r, vista, idMundo);
            }
            int erro = GL11.glGetError();
            if (erro != GL11.GL_NO_ERROR) {
                throw new IllegalStateException("passe_gl_" + erro);
            }
            if (medidas != null) {
                SMBShadowEstado.medidas(medidas.toString());
                System.out.println("[SMB SHADOW] medidas " + medidas);
            }
        } finally {
            tempo.fechar();
            corpos.soltar();
            estado.restaurar();
            GLStateRenderThread.restore();
            SpriteRenderer.ringBuffer.restoreVbos = true;
            SpriteRenderer.ringBuffer.restoreBoundTextures = true;
            for (int i = 0; i < 5; i++) {
                GL20.glEnableVertexAttribArray(i);
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        }
        return "desenhado";
    }

    private void soltarCeuOcioso(boolean querMapa) {
        long agora = System.nanoTime();
        if (querMapa) {
            ceuOcioso = 0L;
            return;
        }
        if (ceuOcioso == 0L) {
            ceuOcioso = agora;
            return;
        }
        if (agora - ceuOcioso > 30_000_000_000L && (mapa.temAlvos() || copa.frente() != null || corpos.camada().fbo != 0 || grosso.textura() != 0)) {
            mapa.liberarAlvos();
            copa.liberar();
            corpos.soltarCamada();
            grosso.liberar();
            ceuSolto++;
        }
    }

    private long vram() {
        long copia = (long) copiaLargura * copiaAltura * 4L;
        return copia + mapa.vram() + copa.vram() + corpos.vram() + grosso.vram() + luzes.vram() + anterior.bytes() + 4L * 12L;
    }

    private void guardarAnterior() {
        if (!SMBShadowEstado.misturaTempo()) {
            if (anterior.fbo != 0) {
                anterior.liberar();
            }
            misturando = false;
            geracaoPendente = Long.MIN_VALUE;
            return;
        }
        SMBShadowAlvo frenteMapa = mapa.frente();
        SMBShadowAlvo copaAtual = copa.frente();
        if (frenteMapa == null || copaAtual == null || copaAtual.fbo == 0 || geracaoPendente != Long.MIN_VALUE
                || copaAtual.geracao == frenteMapa.geracao) {
            return;
        }
        if (!anterior.mesmoTamanho(copaAtual)) {
            anterior.criar(copaAtual.largura, copaAtual.altura, true);
        }
        anterior.copiarDe(copaAtual, true);
        geracaoPendente = copaAtual.geracao;
        misturando = false;
    }

    private void confirmarMistura() {
        if (geracaoPendente == Long.MIN_VALUE) {
            return;
        }
        SMBShadowAlvo copaAtual = copa.frente();
        if (copaAtual == null || copaAtual.geracao == geracaoPendente) {
            return;
        }
        geracaoPendente = Long.MIN_VALUE;
        long agora = System.nanoTime();
        double intervalo = ultimaTroca == 0L ? MISTURA_S : (agora - ultimaTroca) / 1.0e9;
        ultimaTroca = agora;
        misturaDur = Math.max(MISTURA_MIN_S, Math.min(MISTURA_S, 0.85 * intervalo));
        misturaInicio = agora;
        misturando = true;
        misturas++;
    }

    private float pesoMistura() {
        if (!misturando || anterior.fbo == 0 || !SMBShadowEstado.misturaTempo()) {
            misturando = false;
            return 1.0f;
        }
        double w = (System.nanoTime() - misturaInicio) / 1.0e9 / misturaDur;
        if (w >= 1.0) {
            misturando = false;
            return 1.0f;
        }
        double s = w < 0.0 ? 0.0 : w;
        return (float) (s * s * (3.0 - 2.0 * s));
    }

    private void prepararGrosso(SMBShadowRetrato r) {
        if (fonte == null) {
            return;
        }
        double texelU = fonte.wu / fonte.largura;
        double texelV = fonte.wv / fonte.altura;
        double abertura = r.ehLua ? SMBShadowEstado.penumbra() * SMBShadowEstado.luaPenumbra() : SMBShadowEstado.penumbra();
        double raioU = Math.max(1.6 * texelU, 1.5 * r.zoom / 64.0) * 2.5 + abertura;
        double raioV = Math.max(1.6 * texelV, 1.5 * r.zoom / 32.0) * 2.5 + abertura;
        double raioTexels = Math.max(raioU / texelU, raioV / texelV) + (mapa.raioPontoTexels() + 1.2);
        int bloco = SMBShadowGrosso.blocoPara(raioTexels);
        garantirAmostrador();
        garantirTela();
        int[] mudou = fonteDinamica && SMBShadowEstado.grossoParcial() && !corpos.mudouTudo() ? corpos.mudou() : null;
        grosso.preparar(fonte.textura, fonteVeu.veu, fonte.largura, fonte.altura, copa.trocas(),
                fonteDinamica, bloco, amostradorBruto, vboTela, programas, mudou);
    }

    private void garantirAmostrador() {
        if (amostradorBruto == 0) {
            amostradorBruto = GL33.glGenSamplers();
            GL33.glSamplerParameteri(amostradorBruto, GL14.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL33.glSamplerParameteri(amostradorBruto, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        }
    }

    private void garantirTela() {
        if (vboTela == 0) {
            vboTela = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboTela);
            try (MemoryStack pilha = MemoryStack.stackPush()) {
                FloatBuffer f = pilha.floats(-1f, -1f, 1f, -1f, 1f, 1f, -1f, -1f, 1f, 1f, -1f, 1f);
                GL15.glBufferData(GL15.GL_ARRAY_BUFFER, f, GL15.GL_STATIC_DRAW);
            }
        }
    }

    private void medirAmbiente(StringBuilder m, SMBShadowGLState estado, int idMundo, SMBShadowRetrato r) {
        int[] v = estado.vista();
        int perfil = GL11.glGetInteger(GL32.GL_CONTEXT_PROFILE_MASK);
        int tipo = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
        int nome = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME);
        int formato = 0;
        int largura = 0;
        int altura = 0;
        if (tipo == GL30.GL_RENDERBUFFER) {
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, nome);
            formato = GL30.glGetRenderbufferParameteri(GL30.GL_RENDERBUFFER, GL30.GL_RENDERBUFFER_INTERNAL_FORMAT);
            largura = GL30.glGetRenderbufferParameteri(GL30.GL_RENDERBUFFER, GL30.GL_RENDERBUFFER_WIDTH);
            altura = GL30.glGetRenderbufferParameteri(GL30.GL_RENDERBUFFER, GL30.GL_RENDERBUFFER_HEIGHT);
        }
        int[] s = new int[4];
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            java.nio.IntBuffer b = pilha.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, b);
            b.get(s);
        }
        m.append("fbo=").append(GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)).append("/")
                .append(GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING)).append("/esperado=").append(idMundo);
        m.append(",perfilMascara=").append(perfil);
        m.append(",versao=").append(GL11.glGetString(GL11.GL_VERSION));
        m.append(",vista=").append(v[0]).append(":").append(v[1]).append(":").append(v[2]).append(":").append(v[3]);
        m.append(",tela=").append(r.telaLargura).append("x").append(r.telaAltura);
        m.append(",recorte=").append(GL11.glIsEnabled(GL11.GL_SCISSOR_TEST) ? "on" : "off").append(":").append(s[0]).append(":")
                .append(s[1]).append(":").append(s[2]).append(":").append(s[3]);
        m.append(",estencil=").append(GL11.glIsEnabled(GL11.GL_STENCIL_TEST) ? "on" : "off");
        m.append(",profTipo=").append(tipo == GL30.GL_RENDERBUFFER ? "renderbuffer" : tipo == GL11.GL_TEXTURE ? "textura" : String.valueOf(tipo));
        m.append(",profFormato=0x").append(Integer.toHexString(formato));
        m.append(",profTam=").append(largura).append("x").append(altura);
        m.append(String.format(Locale.ROOT, ",zoom=%.3f,off=%.1f:%.1f,cw=%d:%d,tremor=%.4f:%.4f", r.zoom, r.offX, r.offY,
                r.cwx, r.cwy, r.tremorX, r.tremorY));
    }

    private void copiarProfundidade(int[] vista, int idMundo, StringBuilder medidas) {
        int w = vista[2];
        int h = vista[3];
        for (int i = 0; i < 8; i++) {
            int pendente = GL11.glGetError();
            if (pendente == GL11.GL_NO_ERROR) {
                break;
            }
            SMBShadowEstado.errosAnteriores.incrementAndGet();
            SMBShadowEstado.recusar("gl_pendente_antes_da_copia_" + pendente);
        }
        int tipo = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
        int nome = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME);
        if (copiaModo == 0 || idMundo != anexoFbo || tipo != anexoTipo || nome != anexoNome) {
            anexoFbo = idMundo;
            anexoTipo = tipo;
            anexoNome = nome;
            anexoFormato = formatoDoAnexo(tipo, nome);
            if (tipo == GL30.GL_RENDERBUFFER && anexoFormato == GL30.GL_DEPTH24_STENCIL8 && SMBShadowAlvo.copiaCrua()) {
                copiaModo = COPIA_IMAGEM;
            } else if (anexoFormato != 0) {
                copiaModo = COPIA_BLIT;
            } else {
                copiaModo = COPIA_TEXTURA;
            }
            System.out.println("[SMB SHADOW] profundidade do mundo: " + anexo() + " copia=" + copiaModo);
        }
        int formatoDesejado = copiaModo == COPIA_TEXTURA ? GL14.GL_DEPTH_COMPONENT24 : anexoFormato;
        if (texCopia == 0 || w != copiaLargura || h != copiaAltura || formatoDesejado != copiaFormato) {
            alocarCopia(w, h, formatoDesejado);
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        if (copiaModo == COPIA_IMAGEM) {
            GL43.glCopyImageSubData(nome, GL30.GL_RENDERBUFFER, 0, vista[0], vista[1], 0, texCopia, GL11.GL_TEXTURE_2D, 0, 0, 0, 0, w, h, 1);
            int erro = GL11.glGetError();
            if (erro == GL11.GL_NO_ERROR) {
                copiaFeita("copyimage_d24s8", vista, idMundo, medidas);
                return;
            }
            copiaModo = COPIA_BLIT;
            SMBShadowEstado.recusar("copyimage_falhou_" + erro);
        }
        if (copiaModo == COPIA_BLIT) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, idMundo);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fboCopia);
            GL30.glBlitFramebuffer(vista[0], vista[1], vista[0] + w, vista[1] + h, 0, 0, w, h, GL11.GL_DEPTH_BUFFER_BIT,
                    GL11.GL_NEAREST);
            int erro = GL11.glGetError();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, idMundo);
            if (erro == GL11.GL_NO_ERROR) {
                copiaFeita("blit_" + anexo(), vista, idMundo, medidas);
                return;
            }
            copiaModo = COPIA_TEXTURA;
            alocarCopia(w, h, GL14.GL_DEPTH_COMPONENT24);
            SMBShadowEstado.recusar("blit_falhou_" + erro + "_" + anexo());
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texCopia);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, vista[0], vista[1], w, h);
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("copia_profundidade_gl_" + erro + "_" + anexo());
        }
        copiaFeita("copytex_depth24", vista, idMundo, medidas);
    }

    private void copiaFeita(String forma, int[] vista, int idMundo, StringBuilder medidas) {
        SMBShadowEstado.copia(forma);
        if (medidas != null) {
            medidas.append(",copia=").append(forma);
            medidas.append(",copiaConfere=").append(conferirCopia(vista, idMundo));
        }
    }

    private String anexo() {
        String tipo = anexoTipo == GL30.GL_RENDERBUFFER ? "renderbuffer" : anexoTipo == GL11.GL_TEXTURE ? "textura" : "tipo" + anexoTipo;
        return tipo + "_0x" + Integer.toHexString(anexoFormato);
    }

    private static int formatoDoAnexo(int tipo, int nome) {
        if (tipo == GL30.GL_RENDERBUFFER) {
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, nome);
            int formato = GL30.glGetRenderbufferParameteri(GL30.GL_RENDERBUFFER, GL30.GL_RENDERBUFFER_INTERNAL_FORMAT);
            return formatoConhecido(formato) ? formato : 0;
        }
        if (tipo != GL11.GL_TEXTURE) {
            return 0;
        }
        int profundidade = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_DEPTH_SIZE);
        int estencil = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_STENCIL_SIZE);
        int componente = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_READ_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT,
                GL30.GL_FRAMEBUFFER_ATTACHMENT_COMPONENT_TYPE);
        boolean real = componente == GL11.GL_FLOAT;
        if (estencil == 8) {
            return profundidade == 24 && !real ? GL30.GL_DEPTH24_STENCIL8 : profundidade == 32 && real ? GL30.GL_DEPTH32F_STENCIL8 : 0;
        }
        if (estencil != 0) {
            return 0;
        }
        if (real) {
            return profundidade == 32 ? GL30.GL_DEPTH_COMPONENT32F : 0;
        }
        return profundidade == 16 ? GL14.GL_DEPTH_COMPONENT16 : profundidade == 24 ? GL14.GL_DEPTH_COMPONENT24
                : profundidade == 32 ? GL14.GL_DEPTH_COMPONENT32 : 0;
    }

    private static boolean formatoConhecido(int formato) {
        return formato == GL30.GL_DEPTH24_STENCIL8 || formato == GL30.GL_DEPTH32F_STENCIL8 || formato == GL30.GL_DEPTH_COMPONENT32F
                || formato == GL14.GL_DEPTH_COMPONENT16 || formato == GL14.GL_DEPTH_COMPONENT24 || formato == GL14.GL_DEPTH_COMPONENT32;
    }

    private String conferirCopia(int[] vista, int idMundo) {
        int x = vista[2] / 2;
        int y = vista[3] / 2;
        float original;
        float copia;
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            FloatBuffer f = pilha.mallocFloat(1);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, idMundo);
            GL11.glReadPixels(vista[0] + x, vista[1] + y, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, f);
            original = f.get(0);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fboCopia);
            f.clear();
            GL11.glReadPixels(x, y, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, f);
            copia = f.get(0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, idMundo);
        }
        return String.format(Locale.ROOT, "%.7f:%.7f", original, copia);
    }

    private void alocarCopia(int w, int h, int formato) {
        if (texCopia != 0) {
            GL11.glDeleteTextures(texCopia);
        }
        if (fboCopia != 0) {
            GL30.glDeleteFramebuffers(fboCopia);
        }
        texCopia = GL11.glGenTextures();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texCopia);
        GL15.glBindBuffer(org.lwjgl.opengl.GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        boolean comEstencil = formato == GL30.GL_DEPTH24_STENCIL8 || formato == GL30.GL_DEPTH32F_STENCIL8;
        if (formato == GL30.GL_DEPTH24_STENCIL8) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH24_STENCIL8, w, h, 0, GL30.GL_DEPTH_STENCIL,
                    GL30.GL_UNSIGNED_INT_24_8, (ByteBuffer) null);
        } else if (formato == GL30.GL_DEPTH32F_STENCIL8) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH32F_STENCIL8, w, h, 0, GL30.GL_DEPTH_STENCIL,
                    GL30.GL_FLOAT_32_UNSIGNED_INT_24_8_REV, (ByteBuffer) null);
        } else {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, formato, w, h, 0, GL11.GL_DEPTH_COMPONENT,
                    formato == GL30.GL_DEPTH_COMPONENT32F ? GL11.GL_FLOAT : GL11.GL_UNSIGNED_INT, (ByteBuffer) null);
        }
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL11.GL_NONE);
        fboCopia = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fboCopia);
        int anexo = comEstencil ? GL30.GL_DEPTH_STENCIL_ATTACHMENT : GL30.GL_DEPTH_ATTACHMENT;
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, anexo, GL11.GL_TEXTURE_2D, texCopia, 0);
        GL11.glDrawBuffer(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        int estado = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (estado != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("copia_fbo_incompleto_" + Integer.toHexString(estado));
        }
        copiaLargura = w;
        copiaAltura = h;
        copiaFormato = formato;
    }

    private void medirReferencias(StringBuilder m, int[] vista, int idMundo, SMBShadowRetrato r) {
        double[] p = r.referencias;
        double[] rec = new double[3];
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, idMundo);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            FloatBuffer f = pilha.mallocFloat(1);
            for (int i = 0; i + 2 < p.length; i += 3) {
                double tx = SMBShadowConta.telaX(p[i], p[i + 1], r.offX, r.zoom);
                double ty = SMBShadowConta.telaY(p[i], p[i + 1], p[i + 2], r.offY, r.zoom);
                int gx = (int) Math.floor(vista[0] + tx);
                int gy = (int) Math.floor(vista[1] + vista[3] - ty);
                if (gx < vista[0] || gy < vista[1] || gx >= vista[0] + vista[2] || gy >= vista[1] + vista[3]) {
                    m.append(",ref").append(i / 3).append("=fora");
                    continue;
                }
                f.clear();
                GL11.glReadPixels(gx, gy, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, f);
                double lido = f.get(0);
                double esperado = SMBShadowConta.profundidade(p[i], p[i + 1], p[i + 2], r.cwx, r.cwy);
                double cx = gx + 0.5 - vista[0];
                double cy = vista[1] + vista[3] - (gy + 0.5);
                SMBShadowConta.inverter(cx, cy, r.zoom, r.offX, r.offY, lido, r.cwx, r.cwy, rec);
                m.append(String.format(Locale.ROOT, ",ref%d=%s:%.3f:%.3f:%.3f:px%d:%d:D%.7f:E%.7f:dQ%.4f:rec%.3f:%.3f:%.3f",
                        i / 3, r.rotulos[i / 3], p[i], p[i + 1], p[i + 2], gx, gy, lido, esperado,
                        (esperado - lido) / SMBShadowConta.S, rec[0], rec[1], rec[2]));
            }
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, idMundo);
    }

    private SMBShadowProgramas.Programa variante(int bits) {
        SMBShadowProgramas.Programa p = variantes[bits];
        if (p == null) {
            StringBuilder d = new StringBuilder();
            if ((bits & VARIANTE_LUZES) != 0) {
                d.append(SMBShadowProgramas.LUZES).append(' ');
            }
            if ((bits & VARIANTE_DENTRO) != 0) {
                d.append(SMBShadowProgramas.DENTRO).append(' ');
            }
            if ((bits & VARIANTE_DEPURACAO) != 0) {
                d.append("SMB_DEPURACAO ");
            }
            if ((bits & VARIANTE_CAMINHO) != 0) {
                d.append("SMB_CAMINHO ");
            }
            if ((bits & VARIANTE_LEVE) != 0) {
                d.append("SMB_LEVE ");
            }
            if ((bits & VARIANTE_HELI) != 0) {
                d.append(SMBShadowProgramas.HELI).append(' ');
            }
            p = programas.obter(SMBShadowProgramas.TELA, SMBShadowProgramas.RESOLVER, d.toString().trim());
            variantes[bits] = p;
        }
        return p;
    }

    private void resolver(SMBShadowRetrato r, int[] vista, SMBShadowGLState estado) {
        boolean tem = fonte != null;
        boolean dentro = rampaDentro(r, tem);
        int pedido = bits(r.modo, r.receber, SMBShadowEstado.penumbraLeve(), comLuzes, dentro, r.heliVisivel);
        pedido = SMBShadowEstado.variantesTeste() ? pedido : programaDe(pedido);
        SMBShadowProgramas.resolverUsado(SMBShadowEstado.variantesTeste() ? "variantes" : pedido == BASE ? "base" : pedido == SO_DENTRO ? "dentro" : pedido == UNICO ? "unico" : "depuracao");
        SMBShadowProgramas.Programa p = variante(pedido);
        garantirTela();
        garantirAmostrador();
        GL20.glUseProgram(p.id);
        if (pedido == UNICO) {
            desligarNoUnico(p, comLuzes, dentro, r.heliVisivel);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texCopia);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tem ? grosso.texturaFina() : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE2);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tem ? mapa.mascara() : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE3);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tem ? fonte.textura : 0);
        GL33.glBindSampler(3, amostradorBruto);
        GL13.glActiveTexture(GL13.GL_TEXTURE4);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tem ? fonteVeu.veu : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE5);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tem ? fonte.id : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE6);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tem ? grosso.textura() : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE7);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, mascaraCorpos ? corpos.mascara() : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        if (comLuzes) {
            luzes.ligarTexturas();
            luzes.uniformes(p, r);
        }
        if (dentro) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE_DENTRO);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, mapa.dentro());
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL20.glUniform1i(p.local("uDentroMascara"), UNIDADE_DENTRO);
        }
        GL20.glUniform1i(p.local("uIdMapa"), 5);
        GL20.glUniform1i(p.local("uGrosso"), 6);
        GL20.glUniform1i(p.local("uCorpos"), 7);
        GL20.glUniform1i(p.local("uTemCorpos"), mascaraCorpos ? 1 : 0);
        GL20.glUniform3f(p.local("uGrossoGeo"), grosso.bloco(), grosso.largura(), grosso.altura());
        GL20.glUniform1i(p.local("uGrossoFino"), 1);
        GL20.glUniform2f(p.local("uGrossoFinoGeo"), grosso.larguraFina(), grosso.alturaFina());
        GL20.glUniform2i(p.local("uOrigemId"), ((int) r.origemX()) & 127, ((int) r.origemY()) & 127);
        GL20.glUniform1i(p.local("uMapaBruto"), 3);
        GL20.glUniform1i(p.local("uVeuMapa"), 4);
        GL20.glUniform1i(p.local("uProf"), 0);
        GL20.glUniform1i(p.local("uMascara"), 2);
        GL20.glUniform4f(p.local("uVista"), vista[0], vista[1], vista[2], vista[3]);
        GL20.glUniform1f(p.local("uZoom"), (float) r.zoom);
        GL20.glUniform2f(p.local("uOff"), (float) r.offXRelativo(), (float) r.offYRelativo());
        GL20.glUniform2f(p.local("uTremor"), r.corrigirTremor ? (float) r.tremorX : 0f, r.corrigirTremor ? (float) r.tremorY : 0f);
        GL20.glUniform1f(p.local("uS"), (float) SMBShadowConta.S);
        GL20.glUniform1i(p.local("uModo"), r.modo);
        GL20.glUniform1i(p.local("uTemMapa"), tem ? 1 : 0);
        double sx = tem ? fonte.sx : r.sombraLeste;
        double sy = tem ? fonte.sy : r.sombraSul;
        double sxc = r.sombraLesteC;
        double syc = r.sombraSulC;
        GL20.glUniform2f(p.local("uSombra"), (float) sx, (float) sy);
        GL20.glUniform2f(p.local("uSombraC"), (float) sxc, (float) syc);
        GL20.glUniform1f(p.local("uRuidoChao"), SMBShadowEstado.solLiso() ? 1.0f : 0.0f);
        float mistura = tem ? pesoMistura() : 1.0f;
        GL20.glUniform1f(p.local("uMistura"), mistura);
        GL20.glUniform1i(p.local("uMapaBrutoV"), UNIDADE_ANTERIOR);
        GL20.glUniform1i(p.local("uIdMapaV"), UNIDADE_ANTERIOR + 1);
        GL20.glUniform1i(p.local("uVeuMapaV"), UNIDADE_ANTERIOR + 2);
        if (mistura < 0.999f) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE_ANTERIOR);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, anterior.textura);
            GL33.glBindSampler(UNIDADE_ANTERIOR, amostradorBruto);
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE_ANTERIOR + 1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, anterior.id);
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE_ANTERIOR + 2);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, anterior.veu);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL20.glUniform4f(p.local("uMapaGeoV"), (float) (anterior.u0 - (r.origemX() - r.origemY())),
                    (float) (anterior.v0 - (r.origemX() + r.origemY())), (float) (1.0 / anterior.wu), (float) (1.0 / anterior.wv));
            GL20.glUniform2f(p.local("uMapaZV"), (float) anterior.zMax, (float) (1.0 / (anterior.zMax - anterior.zMin)));
            GL20.glUniform2f(p.local("uSombraV"), (float) anterior.sx, (float) anterior.sy);
            GL20.glUniform2f(p.local("uTamMapaV"), anterior.largura, anterior.altura);
        }
        if (tem) {
            GL20.glUniform4f(p.local("uMapaGeo"), (float) (fonte.u0 - (r.origemX() - r.origemY())),
                    (float) (fonte.v0 - (r.origemX() + r.origemY())), (float) (1.0 / fonte.wu), (float) (1.0 / fonte.wv));
            GL20.glUniform2f(p.local("uMapaZ"), (float) fonte.zMax, (float) (1.0 / (fonte.zMax - fonte.zMin)));
            double texelU = fonte.wu / fonte.largura;
            double texelV = fonte.wv / fonte.altura;
            double raio = Math.max(1.6 * texelU, 1.5 * r.zoom / 64.0);
            double raioV = Math.max(1.6 * texelV, 1.5 * r.zoom / 32.0);
            GL20.glUniform2f(p.local("uRaio"), (float) (raio / fonte.wu), (float) (raioV / fonte.wv));
            GL20.glUniform4f(p.local("uMascaraGeo"), (float) mapa.mascaraX0Relativo(r), (float) mapa.mascaraY0Relativo(r),
                    mapa.mascaraZ0(), mapa.mascaraM());
            GL20.glUniform1f(p.local("uMascaraNiveis"), mapa.mascaraNiveis());
            double alcance = (mapa.raioPontoTexels() + 1.2) * texelU + raio;
            double inclinacao = Math.max(0.15, Math.hypot(fonte.sx, fonte.sy));
            GL20.glUniform2f(p.local("uVies"), 0.012f, (float) (0.012 + 1.15 * alcance / inclinacao));
        }
        double aberturaCeu = r.ehLua ? SMBShadowEstado.penumbra() * SMBShadowEstado.luaPenumbra() : SMBShadowEstado.penumbra();
        double lx = -sxc;
        double ly = -syc;
        double lz = SMBShadowConta.ANDAR;
        double n = Math.sqrt(lx * lx + ly * ly + lz * lz);
        GL20.glUniform3f(p.local("uLuz"), (float) (lx / n), (float) (ly / n), (float) (lz / n));
        double comprimento = Math.hypot(sx, sy);
        double elevacao = Math.toDegrees(Math.atan2(lz, Math.max(1e-6, Math.hypot(sxc, syc))));
        double t = Math.max(0.0, Math.min(1.0, (elevacao - SMBShadowEstado.elevacaoBaixa())
                / Math.max(1.0, SMBShadowEstado.elevacaoAlta() - SMBShadowEstado.elevacaoBaixa())));
        double suave = t * t * (3.0 - 2.0 * t);
        double forcaChao = SMBShadowEstado.intensidadeBaixa() + (r.intensidade - SMBShadowEstado.intensidadeBaixa()) * suave;
        double forcaCeu = r.forca * r.escalaCeu;
        float uForca = (float) (forcaCeu * forcaChao);
        float uForcaEmPe = (float) (forcaCeu * r.forcaEmPe * forcaChao / Math.max(0.01, r.intensidade));
        GL20.glUniform1f(p.local("uForca"), uForca);
        GL20.glUniform1f(p.local("uForcaEmPe"), uForcaEmPe);
        GL20.glUniform1f(p.local("uFrio"), r.ehLua ? 0.75f : 0.0f);
        GL20.glUniform1f(p.local("uIncidencia"), (float) SMBShadowEstado.paredeIncidencia());
        GL20.glUniform1f(p.local("uParedePlano"), SMBShadowEstado.paredePlano() ? 1.0f : 0.0f);
        if (dentro) {
            GL20.glUniform4f(p.local("uDentro"), uForca, uForcaEmPe, (float) SMBShadowEstado.janelaBranco(), (float) rampaDentro);
            GL20.glUniform1f(p.local("uCeuJogo"), r.ceuJogo);
            GL20.glUniform1f(p.local("uAberturaDentro"), (float) SMBShadowEstado.janelaMacia());
        }
        GL20.glUniform1f(p.local("uComprimento"), (float) comprimento);
        GL20.glUniform1f(p.local("uAbertura"), (float) aberturaCeu);
        GL20.glUniform4f(p.local("uPonta"), (float) SMBShadowEstado.pontaPerda(), (float) SMBShadowEstado.pontaPerto(),
                (float) SMBShadowEstado.pontaLonge(), (float) (0.6 * SMBShadowEstado.pontaLonge()));
        GL20.glUniform2f(p.local("uTamMapa"), (float) (tem ? fonte.largura : 1), (float) (tem ? fonte.altura : 1));
        GL20.glUniform1i(p.local("uReceber"), r.receber);
        GL20.glUniform1f(p.local("uRecuo"), (float) (r.recuo / Math.sqrt(sxc * sxc + syc * syc + lz * lz)));
        GL20.glUniform4f(p.local("uRasteiro"), (float) SMBShadowEstado.rasteiroCheio(), (float) SMBShadowEstado.rasteiroEmPe(),
                (float) SMBShadowEstado.rasteiroTeto(), SMBShadowEstado.rasteiro() ? 1f : 0f);
        GL20.glUniform2f(p.local("uFino"), (float) SMBShadowEstado.finoDe(), (float) SMBShadowEstado.finoAte());
        if (r.heliVisivel) {
            GL20.glUniform4f(p.local("uHeliPos"), r.heliX, r.heliY, r.heliNivel, r.heliBorda);
            GL20.glUniform4f(p.local("uHeliRumo"), r.heliCos, r.heliSen, r.heliForca * Math.min(1f, r.heliAlfa), r.heliRotor);
            GL20.glUniform4f(p.local("uHeliExtra"), r.heliEscalaLado, 0f, 0f, 0f);
        }
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColorMask(true, true, true, false);
        switch (r.modo) {
            case SMBShadowEstado.MODO_SOMBRA -> {
                GL11.glEnable(GL11.GL_BLEND);
                GL14.glBlendEquation(GL14.GL_FUNC_ADD);
                if (dentro) {
                    GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_SRC_ALPHA);
                } else {
                    GL11.glBlendFunc(GL11.GL_ZERO, GL11.GL_SRC_COLOR);
                }
            }
            case SMBShadowEstado.MODO_GRADE, SMBShadowEstado.MODO_MASCARA, SMBShadowEstado.MODO_LUZES -> {
                GL11.glEnable(GL11.GL_BLEND);
                GL14.glBlendEquation(GL14.GL_FUNC_ADD);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            }
            default -> GL11.glDisable(GL11.GL_BLEND);
        }
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboTela);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
        GL20.glDisableVertexAttribArray(0);
        GL33.glBindSampler(3, 0);
        GL33.glBindSampler(UNIDADE_ANTERIOR, 0);
        for (int u = UNIDADE_ANTERIOR; u < UNIDADE_ANTERIOR + 3; u++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + u);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        if (comLuzes) {
            luzes.desligarTexturas();
        }
        if (dentro) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + UNIDADE_DENTRO);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        }
        SMBShadowEstado.desenhos.incrementAndGet();
        fonte = null;
        fonteVeu = null;
    }

    private boolean rampaDentro(SMBShadowRetrato r, boolean tem) {
        boolean quer = tem && r.jogadorDentro && (r.ehLua ? SMBShadowEstado.luarJanela() : SMBShadowEstado.solJanela())
                && mapa.dentroMascara() > 0 && mapa.dentro() != 0;
        long agora = System.nanoTime();
        double dt = rampaNano == 0L ? 0.0 : Math.min(0.1, (agora - rampaNano) / 1.0e9);
        rampaNano = agora;
        double passo = dt / RAMPA_DENTRO_S;
        rampaDentro = quer ? Math.min(1.0, rampaDentro + passo) : Math.max(0.0, rampaDentro - passo);
        boolean dentro = tem && rampaDentro > 0.0 && mapa.dentro() != 0;
        int vaos = mapa.vaosMascara();
        int quadrados = mapa.dentroMascara();
        if (dentro != dentroAnterior || vaos != vaosAnteriores || quadrados != quadradosAnteriores) {
            dentroAnterior = dentro;
            vaosAnteriores = vaos;
            quadradosAnteriores = quadrados;
            SMBShadowEstado.dentroInfo("variante" + (dentro ? "Dentro" : "Rua") + ":abertura" + vaos + ":dentroQuadrados" + quadrados);
        }
        return dentro;
    }

    void liberar() {
        anterior.liberar();
        misturando = false;
        geracaoPendente = Long.MIN_VALUE;
        luzes.liberar();
        comLuzes = false;
        mascaraCorpos = false;
        mapa.liberar();
        copa.liberar();
        corpos.liberar();
        grosso.liberar();
        fonte = null;
        fonteVeu = null;
        tempo.liberar();
        rampaDentro = 0.0;
        rampaNano = 0L;
        if (amostradorBruto != 0) {
            GL33.glDeleteSamplers(amostradorBruto);
            amostradorBruto = 0;
        }
        if (texCopia != 0) {
            GL11.glDeleteTextures(texCopia);
            texCopia = 0;
        }
        if (fboCopia != 0) {
            GL30.glDeleteFramebuffers(fboCopia);
            fboCopia = 0;
        }
        if (vboTela != 0) {
            GL15.glDeleteBuffers(vboTela);
            vboTela = 0;
        }
        copiaModo = 0;
        anexoFbo = -1;
    }
}
