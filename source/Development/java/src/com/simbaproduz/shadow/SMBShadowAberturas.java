package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.util.Arrays;
import zombie.core.properties.PropertyContainer;
import zombie.iso.IsoObject;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.iso.objects.IsoDoor;
import zombie.iso.objects.IsoThumpable;
import zombie.iso.objects.IsoWindow;
import zombie.iso.objects.IsoWindowFrame;
import zombie.iso.sprite.IsoSprite;

final class SMBShadowAberturas {
    static final int NORTE = 1;
    static final int OESTE = 2;
    private static byte[] passos = new byte[0];
    private static byte[] carimbo = new byte[0];
    private static byte[] comodo = new byte[0];
    private static int[] tocados = new int[1024];
    private static int nTocados;
    private static int geracao;
    private static int nVaos;

    private SMBShadowAberturas() {
    }

    static int lados(IsoObject obj) {
        IsoSprite sp = obj == null ? null : obj.getSprite();
        PropertyContainer p = sp == null ? null : sp.getProperties();
        if (p == null) {
            return 0;
        }
        int lados = 0;
        if (p.has(IsoFlagType.transparentN) || p.has(IsoFlagType.DoorWallN) || p.has(IsoFlagType.doorN) || p.has(IsoFlagType.WindowN)) {
            lados |= NORTE;
        }
        if (p.has(IsoFlagType.transparentW) || p.has(IsoFlagType.DoorWallW) || p.has(IsoFlagType.doorW) || p.has(IsoFlagType.WindowW)) {
            lados |= OESTE;
        }
        if (lados == 0) {
            if (obj instanceof IsoWindow j) {
                lados = j.isNorth() ? NORTE : OESTE;
            } else if (obj instanceof IsoWindowFrame q) {
                lados = q.isNorth() ? NORTE : OESTE;
            } else if (obj instanceof IsoDoor d) {
                lados = d.isNorth() ? NORTE : OESTE;
            } else if (obj instanceof IsoThumpable t && (t.isDoor() || t.isWindow())) {
                lados = t.isNorth() ? NORTE : OESTE;
            }
        }
        return lados;
    }

    static int empacotar(int lx, int ly, int lados) {
        return lx | ly << 3 | lados << 6;
    }

    static void comecar(int tamanho) {
        if (passos.length < tamanho) {
            passos = new byte[tamanho];
            carimbo = new byte[tamanho];
            comodo = new byte[tamanho];
            geracao = 0;
        }
        geracao++;
        if (geracao > 255) {
            Arrays.fill(carimbo, (byte) 0);
            Arrays.fill(comodo, (byte) 0);
            geracao = 1;
        }
        nTocados = 0;
        nVaos = 0;
    }

    static void comodo(int i) {
        comodo[i] = (byte) geracao;
    }

    static void marcar(int m, int x0, int y0, int k, int[] aberturas, int wx, int wy, double sx, double sy) {
        for (int a : aberturas) {
            int lx = a & 7;
            int ly = (a >> 3) & 7;
            int lados = (a >> 6) & 3;
            if ((lados & NORTE) != 0) {
                uma(m, x0, y0, k, wx * 8 + lx, wy * 8 + ly, true, sx, sy);
            }
            if ((lados & OESTE) != 0) {
                uma(m, x0, y0, k, wx * 8 + lx, wy * 8 + ly, false, sx, sy);
            }
        }
    }

    static void gravar(ByteBuffer mascara) {
        for (int j = 0; j < nTocados; j++) {
            int i = tocados[j];
            mascara.put(i, (byte) ((mascara.get(i) & 0xF0) | Math.min(15, passos[i] + 1)));
        }
    }

    static int tocados() {
        return nTocados;
    }

    static int vaos() {
        return nVaos;
    }

    private static boolean dentro(int i) {
        return (comodo[i] & 255) == geracao;
    }

    private static void uma(int m, int x0, int y0, int k, int x, int y, boolean norte, double sx, double sy) {
        int qx0 = x - x0;
        int qy0 = y - y0;
        if (qx0 < 1 || qy0 < 1 || qx0 >= m || qy0 >= m) {
            return;
        }
        int base = k * m * m;
        int ix = x;
        int iy = y;
        if (!dentro(base + qy0 * m + qx0)) {
            if (norte) {
                iy--;
            } else {
                ix--;
            }
            if (!dentro(base + (iy - y0) * m + (ix - x0))) {
                return;
            }
        }
        nVaos++;
        int passosH = Math.max(1, (int) Math.ceil(Math.hypot(sx, sy)));
        double ex = norte ? x + 0.5 : x;
        double ey = norte ? y : y + 0.5;
        for (int h = 0; h <= passosH; h++) {
            int cx = (int) Math.floor(ex + sx * h / passosH) - x0;
            int cy = (int) Math.floor(ey + sy * h / passosH) - y0;
            for (int dy = -1; dy <= 1; dy++) {
                int qy = cy + dy;
                if (qy < 0 || qy >= m) {
                    continue;
                }
                for (int dx = -1; dx <= 1; dx++) {
                    int qx = cx + dx;
                    if (qx < 0 || qx >= m) {
                        continue;
                    }
                    int i = base + qy * m + qx;
                    if (!dentro(i)) {
                        continue;
                    }
                    int d = Math.min(14, Math.abs(qx + x0 - ix) + Math.abs(qy + y0 - iy));
                    if ((carimbo[i] & 255) != geracao) {
                        carimbo[i] = (byte) geracao;
                        passos[i] = (byte) d;
                        if (nTocados == tocados.length) {
                            tocados = Arrays.copyOf(tocados, nTocados * 2);
                        }
                        tocados[nTocados++] = i;
                    } else if (d < passos[i]) {
                        passos[i] = (byte) d;
                    }
                }
            }
        }
    }
}
