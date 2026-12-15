package com.simbaproduz.shadow;

import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

final class SMBShadowTempoGPU {
    private static final int QUADROS = 4;
    private static final int PARTES = 9;
    private final int[][] consultas = new int[QUADROS][PARTES];
    private final boolean[][] usadas = new boolean[QUADROS][PARTES];
    private int quadro;
    private int aberta = -1;

    void comecarQuadro() {
        if (consultas[0][0] == 0) {
            for (int q = 0; q < QUADROS; q++) {
                for (int p = 0; p < PARTES; p++) {
                    consultas[q][p] = GL15.glGenQueries();
                }
            }
        }
        quadro = (quadro + 1) % QUADROS;
        for (int p = 0; p < PARTES; p++) {
            if (!usadas[quadro][p]) {
                continue;
            }
            int id = consultas[quadro][p];
            if (GL15.glGetQueryObjecti(id, GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
                long ns = GL33.glGetQueryObjecti64(id, GL15.GL_QUERY_RESULT);
                SMBShadowMedidor.somar(p < 6 ? SMBShadowMedidor.GPU_ESTATICO + p : p == 6 ? SMBShadowMedidor.GPU_GROSSO : p == 7 ? SMBShadowMedidor.GPU_LUZES : SMBShadowMedidor.GPU_MISTURA, ns / 1000.0);
                if (p == 0 && ns > 2_000_000L) {
                    SMBShadowMedidor.fatiaAcima2ms();
                }
            }
            usadas[quadro][p] = false;
        }
    }

    void abrir(int parte) {
        if (consultas[0][0] == 0 || aberta >= 0) {
            return;
        }
        GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, consultas[quadro][parte]);
        usadas[quadro][parte] = true;
        aberta = parte;
    }

    void fechar() {
        if (aberta < 0) {
            return;
        }
        GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
        aberta = -1;
    }

    void liberar() {
        if (aberta >= 0) {
            fechar();
        }
        if (consultas[0][0] != 0) {
            for (int q = 0; q < QUADROS; q++) {
                for (int p = 0; p < PARTES; p++) {
                    GL15.glDeleteQueries(consultas[q][p]);
                    consultas[q][p] = 0;
                    usadas[q][p] = false;
                }
            }
        }
    }
}
