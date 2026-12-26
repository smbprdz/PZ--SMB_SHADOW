package com.simbaproduz.shadow;

import zombie.core.textures.Texture;

final class SMBShadowCena {
    static final int PAREDE_N = 1;
    static final int PAREDE_W = 2;
    static final int PISO = 3;
    static final int RELEVO = 4;
    static final int VEU_N = 5;
    static final int VEU_W = 6;
    static final int CANTEIRO = 7;
    static final int CERCA_N = 8;
    static final int CERCA_W = 9;

    final long versao;
    final Nivel[] niveis;
    final int nivelMin;
    final int nivelMax;
    final int projetores;
    final int arvores;

    SMBShadowCena(long versao, Nivel[] niveis, int nivelMin, int nivelMax) {
        this.versao = versao;
        this.niveis = niveis;
        this.nivelMin = nivelMin;
        this.nivelMax = nivelMax;
        int n = 0;
        int a = 0;
        for (Nivel nivel : niveis) {
            n += nivel.projetores().length;
            a += nivel.arvores().length;
        }
        this.projetores = n;
        this.arvores = a;
    }

    static final int ARVORE = 0;
    static final int MOITA = 1;
    static final int CAPIM = 2;
    static final int HORTA = 3;

    record Nivel(int wx, int wy, int z, long exterior, long existe, long comodo, long coberto, int[] aberturas, Projetor[] projetores, Arvore[] arvores) {
    }

    static final float SEM_CORTE = 1.0e9f;

    record Arvore(int tipo, int x, int y, int z, Mapa tronco, Mapa copa, int largura, int altura, int vento, float corte) {
    }

    record Mapa(Texture textura, float ox, float oy, float largura, float altura, float u0, float v0, float du, float dv) {
        static Mapa sobre(Texture t, float soffX, float soffY) {
            if (t == null) {
                return null;
            }
            int w = t.getWidth();
            int h = t.getHeight();
            int whw = t.getWidthHW();
            int hhw = t.getHeightHW();
            if (w <= 0 || h <= 0 || whw <= 0 || hhw <= 0) {
                return null;
            }
            return new Mapa(t, soffX + t.offsetX, soffY + t.offsetY, w, h, t.getXStart(), t.getYStart(),
                    1.0f / whw, 1.0f / hhw);
        }
    }

    record Projetor(int tipo, int x, int y, int z, Mapa cor, Mapa prof, SMBShadowPoste.Parte poste, boolean cerca) {
        Projetor(int tipo, int x, int y, int z, Mapa cor, Mapa prof, SMBShadowPoste.Parte poste) {
            this(tipo, x, y, z, cor, prof, poste, false);
        }

        Projetor(int tipo, int x, int y, int z, Mapa cor, Mapa prof) {
            this(tipo, x, y, z, cor, prof, null);
        }
    }
}
