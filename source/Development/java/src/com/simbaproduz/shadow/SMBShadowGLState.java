package com.simbaproduz.shadow;

import java.nio.IntBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;
import zombie.core.ShaderHelper;

final class SMBShadowGLState {
    static final int UNIDADES = 8;
    static final int ATRIBUTOS = 8;
    private static final int ATRIBUTOS_DO_JOGO = 5;
    private static final SMBShadowProgramRestore.Operations PROGRAMA = new SMBShadowProgramRestore.Operations() {
        @Override
        public void smbForget() {
            ShaderHelper.forgetCurrentlyBound();
        }

        @Override
        public void smbBindZero() {
            GL20.glUseProgram(0);
        }

        @Override
        public void smbBindTracked(int program) {
            ShaderHelper.glUseProgramObjectARB(program);
        }
    };

    private int programa;
    private int texturaAtiva;
    private final int[] texturas = new int[UNIDADES];
    private int arrayBuffer;
    private int elementos;
    private int unpack;
    private int renderbuffer;
    private int fbo;
    private final int[] vista = new int[4];
    private boolean face;
    private int eqRgb;
    private int eqAlfa;
    private final float[] corLimpeza = new float[4];
    private final boolean[] atributoExtra = new boolean[ATRIBUTOS - ATRIBUTOS_DO_JOGO];

    void capturar(int fboDoMundo) {
        fbo = fboDoMundo;
        programa = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        texturaAtiva = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        for (int i = 0; i < UNIDADES; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            texturas[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        }
        GL13.glActiveTexture(texturaAtiva);
        arrayBuffer = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        elementos = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
        unpack = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        renderbuffer = GL11.glGetInteger(GL30.GL_RENDERBUFFER_BINDING);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            IntBuffer v = pilha.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, v);
            v.get(vista);
        }
        face = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        try (MemoryStack pilha = MemoryStack.stackPush()) {
            java.nio.FloatBuffer c = pilha.mallocFloat(4);
            GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, c);
            c.get(corLimpeza);
        }
        eqRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        eqAlfa = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        for (int i = ATRIBUTOS_DO_JOGO; i < ATRIBUTOS; i++) {
            atributoExtra[i - ATRIBUTOS_DO_JOGO] = GL20.glGetVertexAttribi(i, GL20.GL_VERTEX_ATTRIB_ARRAY_ENABLED) != 0;
        }
    }

    int[] vista() {
        return vista;
    }

    void restaurar() {
        RuntimeException primeira = null;
        for (int passo = 0; passo < 9; passo++) {
            try {
                passo(passo);
            } catch (RuntimeException | LinkageError falha) {
                if (primeira == null) {
                    primeira = new IllegalStateException("shadow_restore_failed_" + passo, falha);
                } else {
                    primeira.addSuppressed(falha);
                }
            }
        }
        if (primeira != null) {
            throw primeira;
        }
    }

    private void passo(int passo) {
        switch (passo) {
            case 0 -> GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            case 1 -> GL11.glViewport(vista[0], vista[1], vista[2], vista[3]);
            case 2 -> {
                if (face) {
                    GL11.glEnable(GL11.GL_CULL_FACE);
                } else {
                    GL11.glDisable(GL11.GL_CULL_FACE);
                }
                GL11.glDisable(GL32.GL_PROGRAM_POINT_SIZE);
            }
            case 3 -> {
                GL20.glBlendEquationSeparate(eqRgb, eqAlfa);
                GL11.glClearColor(corLimpeza[0], corLimpeza[1], corLimpeza[2], corLimpeza[3]);
                GL33.glBindSampler(3, 0);
                GL33.glBindSampler(0, 0);
            }
            case 4 -> {
                for (int i = 0; i < ATRIBUTOS; i++) {
                    GL33.glVertexAttribDivisor(i, 0);
                    boolean ligado = i < ATRIBUTOS_DO_JOGO || atributoExtra[i - ATRIBUTOS_DO_JOGO];
                    if (ligado) {
                        GL20.glEnableVertexAttribArray(i);
                    } else {
                        GL20.glDisableVertexAttribArray(i);
                    }
                }
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, arrayBuffer);
                GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, elementos);
            }
            case 5 -> SMBShadowProgramRestore.smbRestore(programa, PROGRAMA);
            case 6 -> {
                for (int i = UNIDADES - 1; i >= 0; i--) {
                    GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D, texturas[i]);
                }
                GL13.glActiveTexture(texturaAtiva);
            }
            case 7 -> GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpack);
            default -> GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, renderbuffer);
        }
    }
}
