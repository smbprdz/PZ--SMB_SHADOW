package com.simbaproduz.shadow;

import java.util.Arrays;
import java.util.IdentityHashMap;

final class SMBShadowVagas {
    static final float VANTAGEM_DE_QUEM_TEM_VAGA = 0.8f;

    private float[] dist = new float[256];
    private int nDist;
    private int aceitos;
    private int max;
    private boolean histerese;
    private float limite = Float.MAX_VALUE;
    private IdentityHashMap<Object, Boolean> antes = new IdentityHashMap<>();
    private IdentityHashMap<Object, Boolean> agora = new IdentityHashMap<>();

    void comecar(int maximo, boolean comHisterese) {
        max = maximo;
        limite = Float.MAX_VALUE;
        if (maximo > 0 && nDist > maximo) {
            float ultimoComVaga = SMBShadowGancho.menorPublico(dist, nDist, maximo - 1);
            limite = comHisterese ? 0.5f * (ultimoComVaga + SMBShadowGancho.menorPublico(dist, nDist, maximo)) : ultimoComVaga;
        }
        nDist = 0;
        aceitos = 0;
        IdentityHashMap<Object, Boolean> t = antes;
        antes = agora;
        agora = t;
        agora.clear();
        histerese = comHisterese;
        if (!comHisterese) {
            antes.clear();
        }
    }

    boolean oferecer(Object objeto, float d2) {
        if (max <= 0) {
            return true;
        }
        float d = histerese && antes.containsKey(objeto) ? d2 * VANTAGEM_DE_QUEM_TEM_VAGA : d2;
        if (nDist == dist.length) {
            dist = Arrays.copyOf(dist, dist.length * 2);
        }
        dist[nDist++] = d;
        if (d > limite || aceitos >= max) {
            return false;
        }
        aceitos++;
        if (histerese) {
            agora.put(objeto, Boolean.TRUE);
        }
        return true;
    }
}
