package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryStack;

final class SMBShadowAlvo {
    int fbo;
    int textura;
    int veu;
    int id;
    int largura;
    int altura;
    double u0;
    double v0;
    double wu;
    double wv;
    double zMin;
    double zMax;
    double sx;
    double sy;
    long versao = Long.MIN_VALUE;
    long geracao;
    int zLo;
    int zHi;
    boolean canteiros = true;

    boolean pronto() {
        return fbo != 0;
    }

    boolean mesmoTamanho(SMBShadowAlvo outro) {
        return fbo != 0 && largura == outro.largura && altura == outro.altura && (veu != 0) == (outro.veu != 0);
    }

    void criar(int w, int h, boolean comVeu) {
        liberar();
        largura = w;
        altura = h;
        textura = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, textura);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL14.GL_DEPTH_COMPONENT16, w, h, 0, GL11.GL_DEPTH_COMPONENT,
                GL11.GL_UNSIGNED_SHORT, (ByteBuffer) null);
        parametros(GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_MODE, GL30.GL_COMPARE_REF_TO_TEXTURE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL14.GL_TEXTURE_COMPARE_FUNC, GL11.GL_LEQUAL);
        if (comVeu) {
            veu = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, veu);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            parametros(GL11.GL_LINEAR);
        }
        id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R16, w, h, 0, GL11.GL_RED, GL11.GL_UNSIGNED_SHORT, (ByteBuffer) null);
        parametros(GL11.GL_NEAREST);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, textura, 0);
        if (veu != 0) {
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, veu, 0);
        }
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL11.GL_TEXTURE_2D, id, 0);
        desenharEmTudo();
        GL11.glReadBuffer(GL11.GL_NONE);
        int estado = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (estado != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("mapa_fbo_incompleto_" + Integer.toHexString(estado));
        }
        versao = Long.MIN_VALUE;
    }

    private static void parametros(int filtro) {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filtro);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filtro);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }

    void desenharEmTudo() {
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer b = pilha.mallocInt(2);
            b.put(0, veu != 0 ? GL30.GL_COLOR_ATTACHMENT0 : GL11.GL_NONE);
            b.put(1, GL30.GL_COLOR_ATTACHMENT1);
            GL20.glDrawBuffers(b);
        }
    }

    void limpar() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        desenharEmTudo();
        GL11.glViewport(0, 0, largura, altura);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDepthMask(true);
        GL11.glColorMask(true, true, true, true);
        GL11.glClearDepth(1.0);
        GL11.glClearColor(0f, 0f, 0f, 0f);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_COLOR_BUFFER_BIT);
    }

    static boolean copiaCrua() {
        if (copiaCrua == 0) {
            org.lwjgl.opengl.GLCapabilities c = org.lwjgl.opengl.GL.getCapabilities();
            String fabricante = GL11.glGetString(GL11.GL_VENDOR);
            copiaCrua = (c.OpenGL43 || c.GL_ARB_copy_image) && copiaDiretaSegura(fabricante) ? 1 : 2;
            System.out.println("[SMB SHADOW] copia de imagem: " + (copiaCrua == 1 ? "direta" : "blit") + " (fabricante " + fabricante + ")");
        }
        return copiaCrua == 1;
    }

    static boolean copiaDiretaSegura(String fabricante) {
        String f = fabricante == null ? "" : fabricante.toLowerCase(java.util.Locale.ROOT);
        return f.contains("nvidia") || f.contains("ati technologies") || f.contains("advanced micro devices") || f.equals("amd") || f.equals("x.org");
    }

    private static int copiaCrua;

    private static void imagem(int de, int para, int x0, int y0, int w, int h) {
        GL43.glCopyImageSubData(de, GL11.GL_TEXTURE_2D, 0, x0, y0, 0, para, GL11.GL_TEXTURE_2D, 0, x0, y0, 0, w, h, 1);
    }

    void copiarDe(SMBShadowAlvo origem, boolean comVeu) {
        if (copiaCrua()) {
            imagem(origem.textura, textura, 0, 0, largura, altura);
            imagem(origem.id, id, 0, 0, largura, altura);
            if (comVeu && veu != 0 && origem.veu != 0) {
                imagem(origem.veu, veu, 0, 0, largura, altura);
            }
            copiarGeometria(origem);
            return;
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDepthMask(true);
        GL11.glColorMask(true, true, true, true);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, origem.fbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo);
        GL30.glBlitFramebuffer(0, 0, largura, altura, 0, 0, largura, altura, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer b = pilha.mallocInt(2);
            GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT1);
            b.put(0, GL11.GL_NONE);
            b.put(1, GL30.GL_COLOR_ATTACHMENT1);
            GL20.glDrawBuffers(b);
            GL30.glBlitFramebuffer(0, 0, largura, altura, 0, 0, largura, altura, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            if (comVeu && veu != 0 && origem.veu != 0) {
                GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
                b.put(0, GL30.GL_COLOR_ATTACHMENT0);
                b.put(1, GL11.GL_NONE);
                GL20.glDrawBuffers(b);
                GL30.glBlitFramebuffer(0, 0, largura, altura, 0, 0, largura, altura, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            }
        }
        GL11.glReadBuffer(GL11.GL_NONE);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, origem.fbo);
        GL11.glReadBuffer(GL11.GL_NONE);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        desenharEmTudo();
        copiarGeometria(origem);
    }

    void copiarRegiao(SMBShadowAlvo origem, int x0, int y0, int x1, int y1) {
        if (copiaCrua()) {
            imagem(origem.textura, textura, x0, y0, x1 - x0, y1 - y0);
            imagem(origem.id, id, x0, y0, x1 - x0, y1 - y0);
            return;
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDepthMask(true);
        GL11.glColorMask(true, true, true, true);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, origem.fbo);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbo);
        GL30.glBlitFramebuffer(x0, y0, x1, y1, x0, y0, x1, y1, GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer b = pilha.mallocInt(2);
            GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT1);
            b.put(0, GL11.GL_NONE);
            b.put(1, GL30.GL_COLOR_ATTACHMENT1);
            GL20.glDrawBuffers(b);
            GL30.glBlitFramebuffer(x0, y0, x1, y1, x0, y0, x1, y1, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        }
        GL11.glReadBuffer(GL11.GL_NONE);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, origem.fbo);
        GL11.glReadBuffer(GL11.GL_NONE);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        desenharEmTudo();
    }

    void copiarGeometria(SMBShadowAlvo o) {
        u0 = o.u0;
        v0 = o.v0;
        wu = o.wu;
        wv = o.wv;
        zMin = o.zMin;
        zMax = o.zMax;
        sx = o.sx;
        sy = o.sy;
        zLo = o.zLo;
        zHi = o.zHi;
        canteiros = o.canteiros;
        versao = o.versao;
        geracao = o.geracao;
    }

    long bytes() {
        long n = (long) largura * altura;
        return n * (2L + 2L + (veu != 0 ? 4L : 0L));
    }

    void liberar() {
        if (fbo != 0) {
            GL30.glDeleteFramebuffers(fbo);
            fbo = 0;
        }
        if (textura != 0) {
            GL11.glDeleteTextures(textura);
            textura = 0;
        }
        if (veu != 0) {
            GL11.glDeleteTextures(veu);
            veu = 0;
        }
        if (id != 0) {
            GL11.glDeleteTextures(id);
            id = 0;
        }
        largura = 0;
        altura = 0;
        versao = Long.MIN_VALUE;
    }
}
