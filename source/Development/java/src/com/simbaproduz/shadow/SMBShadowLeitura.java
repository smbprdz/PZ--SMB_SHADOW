package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.util.Locale;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

final class SMBShadowLeitura {
    private static final Object TRAVA = new Object();
    private static final int MAXIMO = 256;
    private static double[] pedido;
    private static String resposta = "";
    private static boolean pronta;

    private SMBShadowLeitura() {
    }

    static boolean pedir(String texto) {
        if (!SMBShadowEstado.leituraTela() || texto == null || texto.isBlank()) {
            return false;
        }
        String[] pontos = texto.split(";");
        if (pontos.length > MAXIMO) {
            return false;
        }
        double[] p = new double[pontos.length * 3];
        for (int i = 0; i < pontos.length; i++) {
            String[] c = pontos[i].split(",");
            if (c.length != 3) {
                return false;
            }
            for (int k = 0; k < 3; k++) {
                p[i * 3 + k] = Double.parseDouble(c[k].trim());
            }
        }
        synchronized (TRAVA) {
            pedido = p;
            resposta = "";
            pronta = false;
        }
        return true;
    }

    static String resposta() {
        synchronized (TRAVA) {
            return pronta ? resposta : "";
        }
    }

    static int[] centro(double x, double y, double z, double offX, double offY, double zoom, int[] vista) {
        double tx = 64.0 * (x - y) - offX;
        double ty = 32.0 * (x + y) - 192.0 * z - offY;
        return new int[] {(int) Math.floor(vista[0] + tx / zoom), (int) Math.floor(vista[1] + vista[3] - ty / zoom)};
    }

    static void ler(SMBShadowRetrato r, int[] vista, int idMundo) {
        if (!SMBShadowEstado.leituraTela()) {
            return;
        }
        double[] p;
        synchronized (TRAVA) {
            p = pedido;
            pedido = null;
        }
        if (p == null) {
            return;
        }
        int leituraAntes = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int pacoteAntes = GL11.glGetInteger(GL21.GL_PIXEL_PACK_BUFFER_BINDING);
        int alinhamentoAntes = GL11.glGetInteger(GL11.GL_PACK_ALIGNMENT);
        ByteBuffer b = MemoryUtil.memAlloc(9 * 4);
        StringBuilder s = new StringBuilder(p.length * 4);
        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, idMundo);
            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            for (int i = 0; i < p.length; i += 3) {
                int[] c = centro(p[i], p[i + 1], p[i + 2], r.offX, r.offY, r.zoom, vista);
                int ix = c[0] - 1;
                int iy = c[1] - 1;
                if (i > 0) {
                    s.append(';');
                }
                if (ix < vista[0] || iy < vista[1] || ix + 3 > vista[0] + vista[2] || iy + 3 > vista[1] + vista[3]) {
                    s.append("-1");
                    continue;
                }
                b.clear();
                GL11.glReadPixels(ix, iy, 3, 3, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
                double soma = 0.0;
                for (int k = 0; k < 9; k++) {
                    soma += 0.299 * (b.get(k * 4) & 255) + 0.587 * (b.get(k * 4 + 1) & 255) + 0.114 * (b.get(k * 4 + 2) & 255);
                }
                s.append(String.format(Locale.ROOT, "%.1f", soma / 9.0));
            }
        } finally {
            MemoryUtil.memFree(b);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, alinhamentoAntes);
            GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, pacoteAntes);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, leituraAntes);
        }
        synchronized (TRAVA) {
            resposta = s.toString();
            pronta = true;
        }
    }
}
