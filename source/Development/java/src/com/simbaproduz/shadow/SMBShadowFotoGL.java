package com.simbaproduz.shadow;

import com.simbaproduz.shadow.SMBShadowFoto.Ajuste;
import com.simbaproduz.shadow.SMBShadowFoto.Zona;
import java.nio.IntBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;
import zombie.core.ShaderHelper;

final class SMBShadowFotoGL {
    private static final int[] CAPACIDADES = {
        GL11.GL_BLEND, GL11.GL_DEPTH_TEST, GL11.GL_STENCIL_TEST, GL11.GL_SCISSOR_TEST,
        GL11.GL_ALPHA_TEST, GL11.GL_CULL_FACE, GL11.GL_DITHER, GL30.GL_FRAMEBUFFER_SRGB
    };
    private final SMBShadowProgramas programas = new SMBShadowProgramas();
    private int textura;
    private int vao;
    private int largura;
    private int altura;
    private int texturaCurvas;
    private int texturaTabela;
    private SMBShadowFotoCurvas curvasSubidas;
    private SMBShadowFotoTabela.Tabela tabelaSubida;

    String desenhar(int mundo, int larguraMundo, int alturaMundo, int larguraTela, int alturaTela,
            SMBShadowFoto.Cor cor) {
        return desenhar(mundo, larguraMundo, alturaMundo, larguraTela, alturaTela, cor, -1);
    }

    String desenhar(int mundo, int larguraMundo, int alturaMundo, int larguraTela, int alturaTela,
            SMBShadowFoto.Cor cor, float divisao) {
        if (mundo == 0 || GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != mundo
                || GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING) != mundo
                || GL11.glGetInteger(GL11.GL_READ_BUFFER) != GL30.GL_COLOR_ATTACHMENT0
                || GL11.glGetInteger(GL20.GL_DRAW_BUFFER0) != GL30.GL_COLOR_ATTACHMENT0) {
            return "fbo_diferente";
        }
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer vista = pilha.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, vista);
            int x = vista.get(0);
            int y = vista.get(1);
            int w = vista.get(2);
            int h = vista.get(3);
            if (x < 0 || y < 0 || w <= 0 || h <= 0 || w > larguraMundo - x || h > alturaMundo - y) {
                return "vista_invalida";
            }
            escrever(x, y, w, h, larguraTela > 0 ? larguraTela : w, alturaTela > 0 ? alturaTela : h, cor, divisao);
        }
        return "desenhado";
    }

    private void escrever(int x, int y, int w, int h, int larguraTela, int alturaTela, SMBShadowFoto.Cor cor,
            float divisao) {
        int programa = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int vaoAnterior = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int unidadeAnterior = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int texturaAnterior = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int amostradorAnterior = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        int curvasAnterior = 0;
        int curvasAmostrador = 0;
        int tabelaAnterior = 0;
        int tabelaAmostrador = 0;
        int unpackAnterior = 0;
        if (cor.curvas().ativa()) {
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            curvasAnterior = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_1D);
            curvasAmostrador = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        }
        if (cor.tabelaAtiva()) {
            GL13.glActiveTexture(GL13.GL_TEXTURE2);
            tabelaAnterior = GL11.glGetInteger(GL12.GL_TEXTURE_BINDING_3D);
            tabelaAmostrador = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
        }
        if ((cor.curvas().ativa() && cor.curvas() != curvasSubidas)
                || (cor.tabelaAtiva() && cor.tabela() != tabelaSubida)) {
            unpackAnterior = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int ligadas = 0;
        for (int i = 0; i < CAPACIDADES.length; i++) {
            if (GL11.glIsEnabled(CAPACIDADES[i])) {
                ligadas |= 1 << i;
                GL11.glDisable(CAPACIDADES[i]);
            }
        }
        try {
            copiar(x, y, w, h);
            var filtro = programas.obter(SMBShadowProgramas.FOTO, SMBShadowProgramas.FOTO);
            if (vao == 0) {
                vao = GL30.glGenVertexArrays();
            }
            GL30.glBindVertexArray(vao);
            GL33.glBindSampler(0, 0);
            GL20.glUseProgram(filtro.id);
            GL20.glUniform1i(filtro.local("uCena"), 0);
            GL20.glUniform2i(filtro.local("uOrigem"), x, y);
            GL20.glUniform1f(filtro.local("uDivisao"), divisao * w);
            GL20.glUniform1i(filtro.local("uCurvas"), 1);
            GL20.glUniform1i(filtro.local("uTabela"), 2);
            boolean curvas = cor.curvas().ativa();
            boolean tabela = cor.tabelaAtiva();
            GL20.glUniform1i(filtro.local("uTemCurvas"), curvas ? 1 : 0);
            GL20.glUniform1i(filtro.local("uTemHsl"), cor.hslAtivo() ? 1 : 0);
            if (cor.hslAtivo()) {
                GL20.glUniform3fv(filtro.local("uHsl[0]"), cor.hsl());
            }
            GL20.glUniform1f(filtro.local("uLutForca"), tabela ? cor.valor(Ajuste.LUT_INTENSIDADE) : 0);
            if (curvas) {
                GL13.glActiveTexture(GL13.GL_TEXTURE1);
                GL33.glBindSampler(1, 0);
                vincularCurvas(cor.curvas());
            }
            if (tabela) {
                GL13.glActiveTexture(GL13.GL_TEXTURE2);
                GL33.glBindSampler(2, 0);
                vincularTabela(cor.tabela());
                GL20.glUniform3fv(filtro.local("uDominioMin"), cor.tabela().minimo());
                GL20.glUniform3fv(filtro.local("uDominioMax"), cor.tabela().maximo());
                GL20.glUniform1f(filtro.local("uLutLado"), cor.tabela().lado());
            }
            GL20.glUniform4f(filtro.local("uCor"), cor.valor(Ajuste.EXPOSICAO), cor.valor(Ajuste.CONTRASTE),
                    cor.valor(Ajuste.TEMPERATURA), cor.valor(Ajuste.SATURACAO));
            GL20.glUniform4f(filtro.local("uTons"), cor.valor(Ajuste.REALCES), cor.valor(Ajuste.SOMBRAS),
                    cor.valor(Ajuste.BRANCOS), cor.valor(Ajuste.PRETOS));
            GL20.glUniform3f(filtro.local("uAjustes"), cor.pivoLinear(), cor.valor(Ajuste.MATIZ),
                    cor.valor(Ajuste.VIBRACAO));
            enviarRoda(filtro.local("uLift"), cor.roda(Zona.LIFT));
            enviarRoda(filtro.local("uGamma"), cor.roda(Zona.GAMMA));
            enviarRoda(filtro.local("uGain"), cor.roda(Zona.GAIN));
            enviarRoda(filtro.local("uDivSombra"), cor.divSombra());
            enviarRoda(filtro.local("uDivRealce"), cor.divRealce());
            GL20.glUniform3f(filtro.local("uCriativo"), cor.valor(Ajuste.DIV_EQUILIBRIO),
                    cor.valor(Ajuste.DESBOTADO), cor.valor(Ajuste.PONTILHADO));
            float vinheta = cor.valor(Ajuste.VINHETA);
            float grao = cor.valor(Ajuste.GRAO);
            GL20.glUniform2f(filtro.local("uForcaEfeitos"), vinheta, grao);
            if (vinheta != 0 || grao != 0 || cor.valor(Ajuste.PONTILHADO) != 0) {
                GL20.glUniform2f(filtro.local("uEscalaTela"), (float) larguraTela / w, (float) alturaTela / h);
                GL20.glUniform2f(filtro.local("uMeiaTela"), larguraTela * 0.5f, alturaTela * 0.5f);
                float raio = 0.86f * cor.valor(Ajuste.VINHETA_TAMANHO);
                float borda = raio + (1 - raio) * (0.35f + 0.65f * cor.valor(Ajuste.VINHETA_SUAVIDADE));
                float meiaDiagonal = (float) Math.hypot(larguraTela * 0.5, alturaTela * 0.5);
                GL20.glUniform2f(filtro.local("uRaiosVinheta"), raio * meiaDiagonal, borda * meiaDiagonal);
                GL20.glUniform1f(filtro.local("uDensidadeGrao"), 1.0f / cor.valor(Ajuste.GRAO_TAMANHO));
            }
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        } finally {
            GL30.glBindVertexArray(vaoAnterior);
            ShaderHelper.forgetCurrentlyBound();
            if (programa == 0) {
                GL20.glUseProgram(0);
            } else {
                ShaderHelper.glUseProgramObjectARB(programa);
            }
            if (unpackAnterior != 0) {
                GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpackAnterior);
            }
            if (cor.curvas().ativa()) {
                GL13.glActiveTexture(GL13.GL_TEXTURE1);
                GL33.glBindSampler(1, curvasAmostrador);
                GL11.glBindTexture(GL11.GL_TEXTURE_1D, curvasAnterior);
            }
            if (cor.tabelaAtiva()) {
                GL13.glActiveTexture(GL13.GL_TEXTURE2);
                GL33.glBindSampler(2, tabelaAmostrador);
                GL11.glBindTexture(GL12.GL_TEXTURE_3D, tabelaAnterior);
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL33.glBindSampler(0, amostradorAnterior);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texturaAnterior);
            GL13.glActiveTexture(unidadeAnterior);
            for (int i = 0; i < CAPACIDADES.length; i++) {
                if ((ligadas & 1 << i) != 0) {
                    GL11.glEnable(CAPACIDADES[i]);
                }
            }
        }
    }

    private void vincularCurvas(SMBShadowFotoCurvas curvas) {
        if (texturaCurvas == 0) {
            texturaCurvas = GL11.glGenTextures();
        }
        int alvo = GL11.GL_TEXTURE_1D;
        GL11.glBindTexture(alvo, texturaCurvas);
        if (curvas != curvasSubidas) {
            amostragem(alvo);
            GL11.glTexImage1D(alvo, 0, GL30.GL_RGBA32F, SMBShadowFotoCurvas.AMOSTRAS, 0,
                    GL11.GL_RGBA, GL11.GL_FLOAT, curvas.tabela());
            curvasSubidas = curvas;
        }
    }

    private void vincularTabela(SMBShadowFotoTabela.Tabela tabela) {
        if (texturaTabela == 0) {
            texturaTabela = GL11.glGenTextures();
        }
        int alvo = GL12.GL_TEXTURE_3D;
        GL11.glBindTexture(alvo, texturaTabela);
        if (tabela != tabelaSubida) {
            amostragem(alvo);
            GL11.glTexParameteri(alvo, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(alvo, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
            int lado = tabela.lado();
            GL12.glTexImage3D(alvo, 0, GL30.GL_RGB32F, lado, lado, lado, 0, GL11.GL_RGB, GL11.GL_FLOAT,
                    tabela.cores());
            tabelaSubida = tabela;
        }
    }

    private static void amostragem(int alvo) {
        GL11.glTexParameteri(alvo, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(alvo, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(alvo, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
    }

    private static void enviarRoda(int local, SMBShadowFoto.Roda roda) {
        GL20.glUniform4f(local, roda.vermelho(), roda.verde(), roda.azul(), roda.luminosidade());
    }

    private void copiar(int x, int y, int w, int h) {
        if (textura == 0) {
            textura = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textura);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        } else {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textura);
        }
        if (w != largura || h != altura) {
            GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, x, y, w, h, 0);
            largura = w;
            altura = h;
        } else {
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, x, y, w, h);
        }
    }

    void montar() {
        programas.obter(SMBShadowProgramas.FOTO, SMBShadowProgramas.FOTO);
    }

    void liberar() {
        if (texturaCurvas != 0) {
            GL11.glDeleteTextures(texturaCurvas);
            texturaCurvas = 0;
            curvasSubidas = null;
        }
        if (texturaTabela != 0) {
            GL11.glDeleteTextures(texturaTabela);
            texturaTabela = 0;
            tabelaSubida = null;
        }
        if (vao != 0) {
            GL30.glDeleteVertexArrays(vao);
            vao = 0;
        }
        if (textura != 0) {
            GL11.glDeleteTextures(textura);
            textura = 0;
            largura = 0;
            altura = 0;
        }
    }
}
