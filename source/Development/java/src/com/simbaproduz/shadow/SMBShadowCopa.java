package com.simbaproduz.shadow;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

final class SMBShadowCopa {
    private static final int FLOATS = 13;
    private static final double PX_POR_TILE = 64.0 * Math.sqrt(2.0);
    private static final double ORCAMENTO_TEXELS = 9_000_000.0;
    private static final float LIMIAR_ALFA = 0.5f;
    private static final float CONTATO = 0.02f;
    private static final long OCIOSO_NS = 10_000_000_000L;

    private record Lote(int textura, int primeiro, int quantos, int passe, float corte) {
    }

    private final SMBShadowAlvo[] alvos = {new SMBShadowAlvo(), new SMBShadowAlvo()};
    private int frente = -1;
    private boolean trabalhando;
    private int trabalho;
    private long geracaoS = Long.MIN_VALUE;
    private long inicioNs;
    private long versaoVbo = Long.MIN_VALUE;
    private double vboOx;
    private double vboOy;
    private int vbo;
    private long bytesVbo;
    private final List<Lote> lotes = new ArrayList<>();
    private float[] medidas = new float[0];
    private int totalQuads;
    private int totalCapim;
    private int totalCortes;
    private double zoomVbo = -1;
    private int opcoesVbo = -1;
    private long regiaoVbo = Long.MIN_VALUE;
    private List<Entrada> ultimasEntradas;
    private double ultimoOx = Double.NaN;
    private double ultimoOy = Double.NaN;
    private long vbosReaproveitados;
    private int troncos;
    private int troncosSemTextura;
    private int proximoQuad;
    private int fatias;
    private SMBShadowProgramas.Programa programa;
    private long trocas;
    private long ultimaTrocaNs;
    private int totalHortas;
    private double hzMedio;
    private boolean noLugar;
    private long usoTrabalhoNs;
    private long soltos;
    private long refeitasNoLugar;

    long trocas() {
        return trocas;
    }

    SMBShadowAlvo frente() {
        return frente < 0 ? null : alvos[frente];
    }

    int quads() {
        return totalQuads;
    }

    long vram() {
        return alvos[0].bytes() + alvos[1].bytes() + bytesVbo;
    }

    String texto() {
        return "arvoresQuads" + totalQuads + ":capim" + totalCapim + ":hortas" + totalHortas + ":copasCortadas" + totalCortes + ":trocas" + trocas + ":hz" + String.format(java.util.Locale.ROOT, "%.1f", hzMedio)
                + ":fatias" + fatias + ":noLugar" + refeitasNoLugar + ":soltos" + soltos + ":vboReaproveitado" + vbosReaproveitados
                + ":troncos" + troncos + ":troncosSemTextura" + troncosSemTextura;
    }

    void preparar(SMBShadowRetrato r, SMBShadowMapa mapa, SMBShadowProgramas programas, SMBShadowTempoGPU tempo) {
        SMBShadowAlvo s = mapa.frente();
        SMBShadowCena cena = r.cena;
        if (s == null || cena == null) {
            return;
        }
        boolean comArvores = r.arvores && cena.arvores > 0;
        if (!trabalhando) {
            boolean novaEstatica = frente < 0 || s.geracao != geracaoS;
            boolean novaLista = comArvores && cena.versao != versaoVbo;
            long agora = System.nanoTime();
            boolean venceu = comArvores && (ventoMexe(r) || SMBShadowEstado.copaForcar()) && agora - inicioNs >= (long) (SMBShadowEstado.copaPasso() * 1.0e9);
            boolean semArvoresAntes = !comArvores && totalQuads > 0;
            boolean novasOpcoes = comArvores && opcoesVbo != SMBShadowEstado.opcoesVegetacao();
            if (!novaEstatica && !novaLista && !venceu && !semArvoresAntes && !novasOpcoes) {
                soltarTrabalhoOcioso(agora);
                return;
            }
            if (comArvores) {
                if (cena.versao != versaoVbo || Math.abs(r.origemX() - vboOx) > 512 || Math.abs(r.origemY() - vboOy) > 512
                        || regiaoVbo != s.geracao || SMBShadowEstado.capimNoZoom(r.zoom) != SMBShadowEstado.capimNoZoom(zoomVbo)
                        || opcoesVbo != SMBShadowEstado.opcoesVegetacao()) {
                    opcoesVbo = SMBShadowEstado.opcoesVegetacao();
                    montar(cena, r, s);
                }
            } else {
                totalQuads = 0;
                lotes.clear();
            }
            noLugar = SMBShadowEstado.copaUmAlvo() && frente >= 0 && cabeNumaFatia(s);
            trabalho = frente < 0 ? 0 : noLugar ? frente : 1 - frente;
            SMBShadowAlvo t = alvos[trabalho];
            if (!t.mesmoTamanho(s)) {
                t.criar(s.largura, s.altura, true);
            }
            if (!noLugar) {
                usoTrabalhoNs = agora;
            }
            if (tempo != null) {
                tempo.abrir(4);
            }
            t.copiarDe(s, true);
            geracaoS = s.geracao;
            inicioNs = agora;
            proximoQuad = 0;
            fatias = 0;
            trabalhando = true;
        }
        SMBShadowAlvo t = alvos[trabalho];
        if (programa == null) {
            programa = programas.obter(SMBShadowProgramas.ARVORE, SMBShadowProgramas.ARVORE);
        }
        if (tempo != null) {
            tempo.abrir(4);
        }
        boolean terminou = !comArvores || totalQuads == 0 || desenhar(t, r, noLugar);
        if (tempo != null) {
            tempo.fechar();
        }
        fatias++;
        if (terminou) {
            trabalhando = false;
            if (noLugar) {
                refeitasNoLugar++;
            }
            frente = trabalho;
            trocas++;
            long agora = System.nanoTime();
            if (ultimaTrocaNs != 0) {
                double hz = 1.0e9 / Math.max(1L, agora - ultimaTrocaNs);
                hzMedio = hzMedio == 0 ? hz : hzMedio * 0.9 + hz * 0.1;
            }
            ultimaTrocaNs = agora;
        }
    }

    private static boolean ventoMexe(SMBShadowRetrato r) {
        for (int i = 1; i < r.nVento; i++) {
            if (r.vento[i] != 0.0f) {
                return true;
            }
        }
        return false;
    }

    private record Entrada(SMBShadowCena.Arvore a, SMBShadowCena.Mapa m, float tipo, int textura, int passe, float corte) {
    }

    private void montar(SMBShadowCena cena, SMBShadowRetrato r, SMBShadowAlvo regiao) {
        vboOx = r.origemX();
        vboOy = r.origemY();
        boolean moitas = SMBShadowEstado.moitas();
        boolean canteiros = SMBShadowEstado.canteiros();
        int hortas = 0;
        boolean capim = SMBShadowEstado.capimNoZoom(r.zoom);
        List<Entrada> entradas = new ArrayList<>();
        int capins = 0;
        int comTronco = 0;
        int semTextura = 0;
        for (SMBShadowCena.Nivel nivel : cena.niveis) {
            for (SMBShadowCena.Arvore a : nivel.arvores()) {
                if (a.tipo() == SMBShadowCena.CAPIM) {
                    if (capim && dentro(a, regiao) && a.tronco().textura().getID() != 0) {
                        entradas.add(new Entrada(a, a.tronco(), 2.0f, a.tronco().textura().getID(), 1, SMBShadowCena.SEM_CORTE));
                        capins++;
                    }
                    continue;
                }
                if (a.tipo() == SMBShadowCena.MOITA && !moitas) {
                    continue;
                }
                if (a.tipo() == SMBShadowCena.HORTA) {
                    if (!canteiros) {
                        continue;
                    }
                    hortas++;
                }
                if (a.tronco() != null) {
                    comTronco++;
                    if (a.tronco().textura().getID() <= 0) {
                        semTextura++;
                    }
                }
                if (a.tronco() != null && a.tronco().textura().getID() != 0) {
                    entradas.add(new Entrada(a, a.tronco(), 0.0f, a.tronco().textura().getID(), 0, SMBShadowCena.SEM_CORTE));
                }
                if (a.copa() != null && a.copa().textura().getID() != 0) {
                    entradas.add(new Entrada(a, a.copa(), 1.0f, a.copa().textura().getID(), 0, a.corte()));
                }
            }
        }
        troncos = comTronco;
        troncosSemTextura = semTextura;
        if (SMBShadowEstado.solEstavel() && vbo != 0 && vboOx == ultimoOx && vboOy == ultimoOy && entradas.equals(ultimasEntradas)) {
            vbosReaproveitados++;
            versaoVbo = cena.versao;
            zoomVbo = r.zoom;
            regiaoVbo = regiao.geracao;
            return;
        }
        ultimasEntradas = new ArrayList<>(entradas);
        ultimoOx = vboOx;
        ultimoOy = vboOy;
        entradas.sort((x, y) -> x.passe() != y.passe() ? Integer.compare(x.passe(), y.passe())
                : x.textura() != y.textura() ? Integer.compare(x.textura(), y.textura()) : Float.compare(x.corte(), y.corte()));
        lotes.clear();
        medidas = new float[entradas.size() * 3];
        FloatBuffer fb = MemoryUtil.memAllocFloat(Math.max(1, entradas.size() * 6 * FLOATS));
        try {
            int texAtual = -1;
            int passeAtual = -1;
            float corteAtual = SMBShadowCena.SEM_CORTE;
            int inicio = 0;
            for (int k = 0; k < entradas.size(); k++) {
                Entrada e = entradas.get(k);
                if (e.textura() != texAtual || e.passe() != passeAtual || e.corte() != corteAtual) {
                    if (k > inicio) {
                        lotes.add(new Lote(texAtual, inicio, k - inicio, passeAtual, corteAtual));
                    }
                    texAtual = e.textura();
                    passeAtual = e.passe();
                    corteAtual = e.corte();
                    inicio = k;
                }
                escrever(fb, e.a(), e.m(), e.tipo());
                medidas[k * 3] = (float) (e.m().largura() / PX_POR_TILE);
                medidas[k * 3 + 1] = e.m().altura();
                medidas[k * 3 + 2] = e.tipo();
            }
            if (entradas.size() > inicio) {
                lotes.add(new Lote(texAtual, inicio, entradas.size() - inicio, passeAtual, corteAtual));
            }
            fb.flip();
            if (vbo == 0) {
                vbo = GL15.glGenBuffers();
            }
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
            bytesVbo = (long) fb.remaining() * 4L;
        } finally {
            MemoryUtil.memFree(fb);
        }
        totalQuads = entradas.size();
        int cortes = 0;
        for (Entrada e : entradas) {
            if (e.corte() < SMBShadowCena.SEM_CORTE) {
                cortes++;
            }
        }
        totalCortes = cortes;
        totalCapim = capins;
        totalHortas = hortas;
        versaoVbo = cena.versao;
        zoomVbo = r.zoom;
        regiaoVbo = regiao.geracao;
    }

    private static boolean dentro(SMBShadowCena.Arvore a, SMBShadowAlvo t) {
        double u = a.x() - a.y();
        double v = a.x() + a.y() + a.z() * 6.0;
        return u + 1.0 >= t.u0 && u - 1.0 <= t.u0 + t.wu && v + 2.0 >= t.v0 && v - 1.0 <= t.v0 + t.wv;
    }

    private void escrever(FloatBuffer fb, SMBShadowCena.Arvore a, SMBShadowCena.Mapa m, float tipo) {
        float bx = (float) (a.x() + 0.5 - vboOx);
        float by = (float) (a.y() + 0.5 - vboOy);
        float linha = tipo > 1.5f ? m.oy() : m.oy() + m.altura() * 0.5f;
        float id = a.tipo() == SMBShadowCena.HORTA ? 1.0f : (float) SMBShadowMapa.idQuadrado(a.x(), a.y());
        for (int k = 0; k < 6; k++) {
            int c = k == 0 || k == 3 ? 0 : k == 1 ? 1 : k == 2 || k == 4 ? 2 : 3;
            float px = c == 0 || c == 3 ? m.ox() : m.ox() + m.largura();
            float py = c <= 1 ? m.oy() : m.oy() + m.altura();
            fb.put(px).put(py).put(bx).put(by).put(a.z());
            fb.put(m.u0() + (px - m.ox()) * m.du()).put(m.v0() + (py - m.oy()) * m.dv());
            fb.put(a.largura()).put(a.altura()).put(linha).put(tipo).put(a.vento()).put(id);
        }
    }

    private boolean cabeNumaFatia(SMBShadowAlvo s) {
        if (totalQuads == 0) {
            return true;
        }
        double sombra = Math.hypot(s.sx, s.sy);
        double senE = SMBShadowConta.ANDAR / Math.sqrt(SMBShadowConta.ANDAR * SMBShadowConta.ANDAR + sombra * sombra);
        double cosE = sombra / Math.sqrt(SMBShadowConta.ANDAR * SMBShadowConta.ANDAR + sombra * sombra);
        double densidade = (s.largura / s.wu) * (s.altura / s.wv);
        double soma = 0.0;
        for (int k = 0; k < totalQuads; k++) {
            soma += area(k, sombra, senE, cosE) * densidade;
            if (soma >= ORCAMENTO_TEXELS) {
                return false;
            }
        }
        return true;
    }

    private void soltarTrabalhoOcioso(long agora) {
        if (frente < 0 || trabalhando) {
            return;
        }
        SMBShadowAlvo outro = alvos[1 - frente];
        if (outro.fbo != 0 && agora - usoTrabalhoNs > OCIOSO_NS) {
            outro.liberar();
            soltos++;
        }
    }

    private boolean desenhar(SMBShadowAlvo t, SMBShadowRetrato r, boolean inteiro) {
        double s = Math.hypot(t.sx, t.sy);
        double senE = SMBShadowConta.ANDAR / Math.sqrt(SMBShadowConta.ANDAR * SMBShadowConta.ANDAR + s * s);
        double cosE = s / Math.sqrt(SMBShadowConta.ANDAR * SMBShadowConta.ANDAR + s * s);
        double densidade = (t.largura / t.wu) * (t.altura / t.wv);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, t.fbo);
        t.desenharEmTudo();
        GL11.glViewport(0, 0, t.largura, t.altura);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        SMBShadowMapa.mascaras(false, true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
        SMBShadowProgramas.Programa p = programa;
        GL20.glUseProgram(p.id);
        GL20.glUniform2f(p.local("uDeslocLote"), (float) (vboOx - r.origemX()), (float) (vboOy - r.origemY()));
        GL20.glUniform2f(p.local("uSombra"), (float) t.sx, (float) t.sy);
        GL20.glUniform4f(p.local("uMapaGeo"), (float) (t.u0 - (r.origemX() - r.origemY())),
                (float) (t.v0 - (r.origemX() + r.origemY())), (float) (1.0 / t.wu), (float) (1.0 / t.wv));
        GL20.glUniform2f(p.local("uMapaZ"), (float) t.zMax, (float) (1.0 / (t.zMax - t.zMin)));
        GL20.glUniform2f(p.local("uLuzDir"), (float) (s > 1e-6 ? t.sx / s : 0.0), (float) (s > 1e-6 ? t.sy / s : 1.0));
        GL20.glUniform2f(p.local("uSenCos"), (float) senE, (float) cosE);
        GL20.glUniform1fv(p.local("uVento"), r.vento);
        GL20.glUniform1f(p.local("uLimiar"), LIMIAR_ALFA);
        GL20.glUniform1f(p.local("uFiltro"), SMBShadowEstado.solLiso() ? 1.0f : 0.0f);
        GL20.glUniform1f(p.local("uContato"), SMBShadowEstado.arvorePe() ? CONTATO : 0.0f);
        GL20.glUniform1i(p.local("uCor"), 0);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        int passo = FLOATS * 4;
        for (int i = 0; i < 5; i++) {
            GL20.glEnableVertexAttribArray(i);
        }
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, passo, 0L);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, passo, 8L);
        GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, passo, 20L);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_FLOAT, false, passo, 28L);
        GL20.glVertexAttribPointer(4, 2, GL11.GL_FLOAT, false, passo, 44L);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        double orcamento = ORCAMENTO_TEXELS;
        int quad = proximoQuad;
        int passeAtivo = -1;
        GL20.glUniform1i(p.local("uModoVeu"), 0);
        GL20.glUniform1f(p.local("uAlturaCapim"), (float) Math.max(0.02, 0.5 / Math.max(0.3, s)));
        GL20.glUniform1f(p.local("uDensidadeCapim"), (float) SMBShadowEstado.capimForca());
        for (Lote l : lotes) {
            int fimLote = l.primeiro() + l.quantos();
            if (quad >= fimLote) {
                continue;
            }
            int de = Math.max(quad, l.primeiro());
            int ate = de;
            while (ate < fimLote && (inteiro || orcamento > 0 || ate == de)) {
                orcamento -= area(ate, s, senE, cosE) * densidade;
                ate++;
            }
            if (l.passe() != passeAtivo) {
                passeAtivo = l.passe();
                if (passeAtivo == 1) {
                    GL11.glDepthMask(false);
                    GL30.glColorMaski(0, false, false, true, true);
                    GL30.glColorMaski(1, false, false, false, false);
                    GL11.glEnable(GL11.GL_BLEND);
                    GL14.glBlendEquation(GL14.GL_MAX);
                    GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
                } else {
                    GL11.glDepthMask(true);
                    SMBShadowMapa.mascaras(false, true);
                    GL11.glDisable(GL11.GL_BLEND);
                }
                GL20.glUniform1i(p.local("uModoVeu"), passeAtivo);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, l.textura());
            GL20.glUniform1f(p.local("uCorteTronco"), SMBShadowEstado.arvorePe() ? l.corte() : SMBShadowCena.SEM_CORTE);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, de * 6, (ate - de) * 6);
            quad = ate;
            if (!inteiro && orcamento <= 0) {
                break;
            }
        }
        proximoQuad = quad;
        GL11.glDepthMask(true);
        SMBShadowMapa.mascaras(false, true);
        GL11.glDisable(GL11.GL_BLEND);
        GL14.glBlendEquation(GL14.GL_FUNC_ADD);
        for (int i = 0; i < 5; i++) {
            GL20.glDisableVertexAttribArray(i);
        }
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("copa_gl_" + erro);
        }
        return proximoQuad >= totalQuads;
    }

    private double area(int k, double s, double senE, double cosE) {
        double w = medidas[k * 3];
        double hPx = medidas[k * 3 + 1];
        if (medidas[k * 3 + 2] > 1.5f) {
            return 2.0 * w * 0.5 + 0.1;
        }
        if (medidas[k * 3 + 2] < 0.5f) {
            return 2.0 * w * (hPx / 192.0) * s + 2.0 * w * w * 0.05;
        }
        return 2.0 * w * (hPx * SMBShadowConta.ANDAR / 192.0) / Math.max(0.2, senE) + 0.0 * cosE;
    }

    void liberar() {
        for (SMBShadowAlvo a : alvos) {
            a.liberar();
        }
        if (vbo != 0) {
            GL15.glDeleteBuffers(vbo);
            vbo = 0;
        }
        frente = -1;
        trabalhando = false;
        noLugar = false;
        versaoVbo = Long.MIN_VALUE;
        geracaoS = Long.MIN_VALUE;
        totalQuads = 0;
        lotes.clear();
        programa = null;
        bytesVbo = 0;
    }
}
