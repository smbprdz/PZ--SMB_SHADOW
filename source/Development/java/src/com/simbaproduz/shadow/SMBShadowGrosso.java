package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;

final class SMBShadowGrosso {
    private static final int NIVEL1 = 8;

    private int fbo1;
    private int tex1;
    private int w1;
    private int h1;
    private int fbo2;
    private int tex2;
    private int w2;
    private int h2;
    private int bloco;
    private int fonteTextura;
    private long fonteGeracao = Long.MIN_VALUE;
    private int fonteBloco;
    private boolean fonteDinamica;
    private long celulasRefeitas;
    private SMBShadowProgramas.Programa prog1;
    private SMBShadowProgramas.Programa prog2;

    int textura() {
        return tex2;
    }

    int bloco() {
        return bloco;
    }

    int texturaFina() {
        return tex1;
    }

    int larguraFina() {
        return w1;
    }

    int alturaFina() {
        return h1;
    }

    int largura() {
        return w2;
    }

    int altura() {
        return h2;
    }

    long vram() {
        return 8L * ((long) w1 * h1 + (long) w2 * h2);
    }

    static int blocoPara(double raioTexels) {
        int b = 16;
        while (b < 2.0 * (raioTexels + 2.0) && b < 256) {
            b <<= 1;
        }
        return b;
    }

    long celulasRefeitas() {
        return celulasRefeitas;
    }

    void preparar(int texDepth, int texVeu, int largura, int altura, long geracao, boolean dinamico, int blocoDesejado,
            int amostradorBruto, int vboTela, SMBShadowProgramas programas, int[] mudou) {
        boolean mesmaFonte = texDepth == fonteTextura && geracao == fonteGeracao && blocoDesejado == fonteBloco && tex2 != 0;
        if (!dinamico && mesmaFonte) {
            return;
        }
        boolean parcial = dinamico && mesmaFonte && fonteDinamica && mudou != null;
        if (prog1 == null) {
            prog1 = programas.obter(SMBShadowProgramas.TELA, SMBShadowProgramas.GROSSO1);
            prog2 = programas.obter(SMBShadowProgramas.TELA, SMBShadowProgramas.GROSSO2);
        }
        int nw1 = (largura + NIVEL1 - 1) / NIVEL1;
        int nh1 = (altura + NIVEL1 - 1) / NIVEL1;
        if (fbo1 == 0 || nw1 != w1 || nh1 != h1) {
            liberar1();
            w1 = nw1;
            h1 = nh1;
            tex1 = textura(w1, h1);
            fbo1 = fbo(tex1);
        }
        bloco = blocoDesejado;
        int passos = bloco / NIVEL1;
        int nw2 = (w1 + passos - 1) / passos;
        int nh2 = (h1 + passos - 1) / passos;
        if (fbo2 == 0 || nw2 != w2 || nh2 != h2) {
            liberar2();
            w2 = nw2;
            h2 = nh2;
            tex2 = textura(w2, h2);
            fbo2 = fbo(tex2);
        }
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColorMask(true, true, true, true);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboTela);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo1);
        GL11.glViewport(0, 0, w1, h1);
        int cx0 = 0;
        int cy0 = 0;
        int cx1 = w1;
        int cy1 = h1;
        if (parcial) {
            cx0 = Math.max(0, mudou[0] / NIVEL1);
            cy0 = Math.max(0, mudou[1] / NIVEL1);
            cx1 = Math.min(w1, (mudou[2] + NIVEL1 - 1) / NIVEL1);
            cy1 = Math.min(h1, (mudou[3] + NIVEL1 - 1) / NIVEL1);
            if (cx1 <= cx0 || cy1 <= cy0) {
                GL20.glDisableVertexAttribArray(0);
                celulasRefeitas = 0;
                return;
            }
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(cx0, cy0, cx1 - cx0, cy1 - cy0);
        }
        celulasRefeitas = (long) (cx1 - cx0) * (cy1 - cy0);
        GL20.glUseProgram(prog1.id);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texDepth);
        GL33.glBindSampler(0, amostradorBruto);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texVeu);
        GL20.glUniform1i(prog1.local("uMapaBruto"), 0);
        GL20.glUniform1i(prog1.local("uVeuMapa"), 1);
        GL20.glUniform2f(prog1.local("uTamMapa"), largura, altura);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
        GL33.glBindSampler(0, 0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo2);
        GL11.glViewport(0, 0, w2, h2);
        if (parcial) {
            int gx0 = cx0 / passos;
            int gy0 = cy0 / passos;
            int gx1 = Math.min(w2, (cx1 + passos - 1) / passos);
            int gy1 = Math.min(h2, (cy1 + passos - 1) / passos);
            GL11.glScissor(gx0, gy0, Math.max(0, gx1 - gx0), Math.max(0, gy1 - gy0));
        }
        GL20.glUseProgram(prog2.id);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex1);
        GL20.glUniform1i(prog2.local("uNivel1"), 0);
        GL20.glUniform1i(prog2.local("uPassos"), passos);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL20.glDisableVertexAttribArray(0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        fonteTextura = texDepth;
        fonteGeracao = geracao;
        fonteBloco = blocoDesejado;
        fonteDinamica = dinamico;
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("grosso_gl_" + erro);
        }
    }

    void esquecer() {
        fonteDinamica = false;
        fonteTextura = 0;
        fonteGeracao = Long.MIN_VALUE;
    }

    private static int textura(int w, int h) {
        int t = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, t);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA16, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_SHORT, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return t;
    }

    private static int fbo(int tex) {
        int f = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, f);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer b = pilha.mallocInt(1);
            b.put(0, GL30.GL_COLOR_ATTACHMENT0);
            GL20.glDrawBuffers(b);
        }
        GL11.glReadBuffer(GL11.GL_NONE);
        int estado = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (estado != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("grosso_fbo_incompleto_" + Integer.toHexString(estado));
        }
        return f;
    }

    private void liberar1() {
        if (fbo1 != 0) {
            GL30.glDeleteFramebuffers(fbo1);
            fbo1 = 0;
        }
        if (tex1 != 0) {
            GL11.glDeleteTextures(tex1);
            tex1 = 0;
        }
        w1 = 0;
        h1 = 0;
    }

    private void liberar2() {
        if (fbo2 != 0) {
            GL30.glDeleteFramebuffers(fbo2);
            fbo2 = 0;
        }
        if (tex2 != 0) {
            GL11.glDeleteTextures(tex2);
            tex2 = 0;
        }
        w2 = 0;
        h2 = 0;
    }

    void liberar() {
        liberar1();
        liberar2();
        esquecer();
        prog1 = null;
        prog2 = null;
    }
}
