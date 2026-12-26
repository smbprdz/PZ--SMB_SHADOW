package com.simbaproduz.shadow;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.StampedLock;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.core.opengl.RenderSettings;
import zombie.core.properties.PropertyContainer;
import zombie.core.textures.ColorInfo;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoLightSource;
import zombie.iso.IsoObject;
import zombie.iso.IsoWorld;
import zombie.iso.LightingJNI;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.iso.objects.IsoFire;
import zombie.iso.objects.IsoFireplace;
import zombie.iso.objects.IsoLightSwitch;
import zombie.iso.objects.IsoTelevision;
import zombie.iso.sprite.IsoSprite;
import zombie.network.GameClient;
import zombie.vehicles.BaseVehicle;

public final class SMBShadowLuzes {
    static final int LUZ_FLOATS = 20;
    static final int MAX_LUZES = 64;
    static final int REG_INTS = 3;
    static final int NAO_VISTO = 1;
    static final int MAX_REGISTROS = 16384;
    static final int LADO = 256;
    static final int NIVEIS = 8;
    static final int CELULAS = LADO * LADO * NIVEIS;
    static final int POSTE = 1;
    static final int PAREDE = 2;
    static final int LUMINARIA = 3;
    static final int FOGO = 4;
    static final int LAREIRA = 5;
    static final int TV = 6;
    static final int GENERICO = 7;
    static final int LANTERNA = 8;
    static final int FAROL = 9;
    static final float RAIO_FAROL = 16.0f;
    static final double[] ALTURA = {0.0, 3.6, 2.0, 2.1, 2.6, 2.2, 1.6, 0.9, 1.25, 0.75};
    private static final int TABELA = 1024;
    private static final int TIPOS = 1024;
    private static final StampedLock TABELA_TRAVA = new StampedLock();
    private static final VarHandle SUJAS = MethodHandles.arrayElementVarHandle(long[].class);

    private static volatile boolean armado;
    static final int[] dadosA = new int[CELULAS];
    static final int[] dadosB = new int[CELULAS];
    static final int PAREDE_OESTE = 1;
    static final int PAREDE_NORTE = 2;
    static final int BITS_CELULA = 19;
    private static final byte[] paredesCel = new byte[CELULAS];
    private static final int PUB = 15;
    private static final float PASSO_MANCHA = 0.3f;
    private static final int CORPOS_PUB = 64;
    private static final float PERTO_DO_DESENHADO = 0.35f;
    private static final float[] pubCorpos = new float[2 * SMBShadowLuzesGL.VAGAS * CORPOS_PUB * 2];
    private static final int[] pubCorposN = new int[2 * SMBShadowLuzesGL.VAGAS];
    private static Short[] chaveJogador = new Short[64];
    private static final float[] pub = new float[2 * 256 * PUB];
    private static final int[] pubGeracao = new int[2 * 256];
    private static final float[] pubGlobal = new float[2 * 4];
    private static volatile int pubAtual;
    private static int pubProxima;
    private static long manchasCedidas;
    private static long manchasInteiras;
    private static final long[] sujas = new long[CELULAS / 64];
    private static int cursorSujas;
    private static final LongAdder chamadas = new LongAdder();
    private static final LongAdder gravados = new LongAdder();
    private static long descartados;
    private static long nanosGancho;
    private static long registrosQuadro;
    private static int quadro;

    private static final int[] codId = new int[256];
    private static final int[] codVisto = new int[256];
    private static final int[] tabId = new int[TABELA];
    private static final int[] tabCod = new int[TABELA];
    private static int proximoCodigo = 1;
    private static long codigosTrocados;

    private static final int[] tipoId = new int[TIPOS];
    private static final int[] tipoValor = new int[TIPOS];
    private static final float[] tipoDx = new float[TIPOS];
    private static final float[] tipoDy = new float[TIPOS];

    private static final int[] geracaoCel = new int[CELULAS];
    private static int geracao = 1;
    private static volatile boolean pedirReenvio;
    private static final int ORCAMENTO_VARREDURA = 384;
    private static int varX;
    private static int varY;
    private static int varZ = Integer.MIN_VALUE;
    private static long varridos;
    private static int varAssinatura;
    private static int varPausa;
    private static int lidosPasse;
    private static long nanosVarredura;
    private static final int[] fixoX = new int[8];
    private static final int[] fixoY = new int[8];
    private static final int[] fixoZ = new int[8];
    private static final int[] fixoTipo = new int[8];
    private static int nFixos;
    private static Field campoTochas;
    private static boolean campoTentado;
    private static int candidatasQuadro;
    private static int postesQuadro;
    private static int tochasQuadro;

    private SMBShadowLuzes() {
    }

    static boolean armado() {
        return armado;
    }

    static void armar(boolean valor) {
        if (!valor && armado) {
            pubAtual = 0;
        }
        armado = valor;
    }

    public static void smbQuadrado(IsoGridSquare sq, int jogador, int[] vertices, int n, IsoGridSquare.ResultLight[] lista, boolean visivel) {
        if (!armado || jogador != 0 || sq == null || vertices == null || vertices.length == 0) {
            return;
        }
        boolean medir = SMBShadowMedidor.ligado();
        long t0 = medir ? System.nanoTime() : 0L;
        chamadas.increment();
        registrar(sq, vertices[0], n, lista, null, visivel);
        if (medir) {
            nanosGancho += System.nanoTime() - t0;
        }
    }

    private static void registrar(IsoGridSquare sq, int vertice, int n, IsoGridSquare.ResultLight[] lista, IsoGridSquare.ILighting li, boolean visivel) {
        int x = sq.x;
        int y = sq.y;
        int z = sq.z;
        if ((vertice & 0xFFFFFF) == 0 && n <= 0) {
            int idx = ((z & 7) << 16) | ((y & 255) << 8) | (x & 255);
            dadosA[idx] = (((x >> 8) & 3) << 28) | (((y >> 8) & 3) << 30);
            geracaoCel[idx] = geracao;
            return;
        }
        boolean ext = sq.getRoomID() == -1L;
        int id0 = 0;
        int id1 = 0;
        int id2 = 0;
        int id3 = 0;
        int k = 0;
        boolean outras = false;
        for (int i = 0; i < n; i++) {
            IsoGridSquare.ResultLight rl;
            if (lista != null) {
                rl = i < lista.length ? lista[i] : null;
            } else {
                rl = li.getResultLight(i);
            }
            if (rl == null) {
                continue;
            }
            if ((rl.flags & IsoGridSquare.ResultLight.RLF_ROOMLIGHT) != 0 || k >= 4) {
                outras = true;
                continue;
            }
            switch (k) {
                case 0 -> id0 = rl.id;
                case 1 -> id1 = rl.id;
                case 2 -> id2 = rl.id;
                default -> id3 = rl.id;
            }
            k++;
        }
        paredesCel[((z & 7) << 16) | ((y & 255) << 8) | (x & 255)] = (byte) paredes(sq);
        gravarCelula(x, y, z, vertice, ext, k, outras, id0, id1, id2, id3, visivel);
    }

    static int paredes(IsoGridSquare sq) {
        boolean quina = sq.has(IsoFlagType.WallSE);
        boolean aberta = sq.has(IsoFlagType.open);
        int lados = 0;
        if ((!quina && sq.has(IsoFlagType.cutW) && !sq.has(IsoFlagType.DoorWallW)) || (!aberta && sq.has(IsoFlagType.doorW))) {
            lados |= PAREDE_OESTE;
        }
        if ((!quina && sq.has(IsoFlagType.cutN) && !sq.has(IsoFlagType.DoorWallN)) || (!aberta && sq.has(IsoFlagType.doorN))) {
            lados |= PAREDE_NORTE;
        }
        return lados;
    }

    static void gravarCelula(int x, int y, int z, int vertice, boolean ext, int k, boolean outras, int id0, int id1, int id2, int id3) {
        gravarCelula(x, y, z, vertice, ext, k, outras, id0, id1, id2, id3, true);
    }

    static void gravarCelula(int x, int y, int z, int vertice, boolean ext, int k, boolean outras, int id0, int id1, int id2, int id3, boolean visivel) {
        int idx = ((z & 7) << 16) | ((y & 255) << 8) | (x & 255);
        int cont = outras ? 6 : k;
        int a = (vertice & 0xFFFFFF) | (((cont + 1) & 7) << 24) | ((ext ? 1 : 0) << 27) | (((x >> 8) & 3) << 28) | (((y >> 8) & 3) << 30);
        int bb = cont == 0 && !visivel ? NAO_VISTO : 0;
        if (k > 0) {
            bb = codigo(id0);
        }
        if (k > 1) {
            bb |= codigo(id1) << 8;
        }
        if (k > 2) {
            bb |= codigo(id2) << 16;
        }
        if (k > 3) {
            bb |= codigo(id3) << 24;
        }
        dadosA[idx] = a;
        dadosB[idx] = bb;
        geracaoCel[idx] = geracao;
        gravados.increment();
        marcar(idx >>> 6, 1L << (idx & 63));
    }

    private static long marcar(int palavra, long bits) {
        return (long) SUJAS.getAndBitwiseOr(sujas, palavra, bits);
    }

    static int recolher(int[] reg, int cap) {
        int k = 0;
        int palavras = sujas.length;
        int w = cursorSujas;
        for (int n = 0; n < palavras && k < cap; n++) {
            if (sujas[w] != 0L) {
                long bits = (long) SUJAS.getAndSet(sujas, w, 0L);
                while (bits != 0L && k < cap) {
                    int idx = (w << 6) | Long.numberOfTrailingZeros(bits);
                    bits &= bits - 1;
                    reg[k * REG_INTS] = idx | (paredesCel[idx] << BITS_CELULA);
                    reg[k * REG_INTS + 1] = dadosA[idx];
                    reg[k * REG_INTS + 2] = dadosB[idx];
                    k++;
                }
                if (bits != 0L) {
                    marcar(w, bits);
                    break;
                }
            }
            w = (w + 1) & (palavras - 1);
        }
        cursorSujas = w;
        return k;
    }

    static int pendentes() {
        int n = 0;
        for (long p : sujas) {
            n += Long.bitCount(p);
        }
        return n;
    }

    static void reenviar() {
        pedirReenvio = true;
    }

    static void publicarInicio(float ambExt, float ambInt, float forca, float queda) {
        pubProxima = pubAtual + 1;
        if (pubProxima <= 0) {
            pubProxima = 1;
        }
        int g = (pubProxima & 1) * 4;
        pubGlobal[g] = ambExt;
        pubGlobal[g + 1] = ambInt;
        pubGlobal[g + 2] = forca;
        pubGlobal[g + 3] = queda;
    }

    static void publicar(int camada, int cod1, int cod2, float x, float y, float raio, float corLuma, float dx, float dy, float cone, float peso,
            float exX, float exY, float exRaio, int exVeiculo, float limite2, float[] corpos, int nCorpos) {
        if (camada >= 0 && camada < SMBShadowLuzesGL.VAGAS) {
            int s = (pubProxima & 1) * SMBShadowLuzesGL.VAGAS + camada;
            int m = Math.max(0, Math.min(nCorpos, CORPOS_PUB));
            if (m > 0) {
                System.arraycopy(corpos, 0, pubCorpos, s * CORPOS_PUB * 2, m * 2);
            }
            pubCorposN[s] = m;
        }
        for (int k = 0; k < 2; k++) {
            int cod = (k == 0 ? cod1 : cod2) & 255;
            if (cod == 0) {
                continue;
            }
            int e = (pubProxima & 1) * 256 + cod;
            int o = e * PUB;
            pub[o] = x;
            pub[o + 1] = y;
            pub[o + 2] = raio;
            pub[o + 3] = corLuma;
            pub[o + 4] = dx;
            pub[o + 5] = dy;
            pub[o + 6] = cone;
            pub[o + 7] = peso;
            pub[o + 8] = exX;
            pub[o + 9] = exY;
            pub[o + 10] = exRaio;
            pub[o + 11] = limite2;
            pub[o + 12] = camada;
            pub[o + 13] = k;
            pub[o + 14] = exVeiculo;
            pubGeracao[e] = pubProxima;
        }
    }

    static void publicarFim() {
        pubAtual = pubProxima;
    }

    private static float lumaQuadro(int x, int y, int z, float reserva) {
        int a = dadosA[((z & 7) << 16) | ((y & 255) << 8) | (x & 255)];
        if (((a >>> 24) & 7) == 0 || ((a >>> 28) & 3) != ((x >> 8) & 3) || ((a >>> 30) & 3) != ((y >> 8) & 3)) {
            return reserva;
        }
        return (0.2126f * (a & 255) + 0.7152f * ((a >>> 8) & 255) + 0.0722f * ((a >>> 16) & 255)) / 255.0f;
    }

    static float coberturaMancha(float x, float y, float z, int veiculo) {
        float tira = tiraMancha(x, y, z, veiculo);
        float fade = tira <= 0.0f ? 0.0f : (float) SMBShadowConta.suave(0.05, 0.35, tira);
        if (fade > 0.0f) {
            manchasCedidas++;
        } else {
            manchasInteiras++;
        }
        return fade;
    }

    static float tiraMancha(float x, float y, float z, int veiculo) {
        int gen = pubAtual;
        if (gen <= 0) {
            return 0.0f;
        }
        int qx = (int) Math.floor(x);
        int qy = (int) Math.floor(y);
        int qz = (int) Math.floor(z + 0.02f);
        int idx = ((qz & 7) << 16) | ((qy & 255) << 8) | (qx & 255);
        int a = dadosA[idx];
        int cont = ((a >>> 24) & 7) - 1;
        if (cont <= 0 || ((a >>> 28) & 3) != ((qx >> 8) & 3) || ((a >>> 30) & 3) != ((qy >> 8) & 3)) {
            return 0.0f;
        }
        float t00 = (0.2126f * (a & 255) + 0.7152f * ((a >>> 8) & 255) + 0.0722f * ((a >>> 16) & 255)) / 255.0f;
        float fx = x - qx;
        float fy = y - qy;
        float t10 = lumaQuadro(qx + 1, qy, qz, t00);
        float t01 = lumaQuadro(qx, qy + 1, qz, t00);
        float t11 = lumaQuadro(qx + 1, qy + 1, qz, t00);
        float t = (t00 + (t10 - t00) * fx) * (1.0f - fy) + (t01 + (t11 - t01) * fx) * fy;
        int g = (gen & 1) * 4;
        float amb = ((a >>> 27) & 1) != 0 ? pubGlobal[g] : pubGlobal[g + 1];
        float forca = pubGlobal[g + 2];
        float queda = pubGlobal[g + 3];
        t = Math.max(t, amb);
        int b = dadosB[idx];
        float soma = 0.0f;
        float sel = 0.0f;
        int vistas = 0;
        int casadas = 0;
        for (int k = 0; k < 4; k++) {
            int cod = (b >>> (8 * k)) & 255;
            if (cod == 0) {
                continue;
            }
            int e = (gen & 1) * 256 + cod;
            if (pubGeracao[e] != gen) {
                continue;
            }
            int o = e * PUB;
            casadas++;
            int camada = (int) pub[o + 12];
            if ((vistas & (1 << camada)) != 0) {
                continue;
            }
            vistas |= 1 << camada;
            float dx = x - pub[o];
            float dy = y - pub[o + 1];
            float d2 = dx * dx + dy * dy;
            float dist = (float) Math.sqrt(d2);
            float raio = pub[o + 2];
            float q = Math.max(0.0f, Math.min(1.0f, 1.0f - dist / raio));
            float qp = dist > 1.0e-3f ? Math.max(0.0f, Math.min(1.0f, 1.0f - (dist + PASSO_MANCHA) / raio)) : q;
            float w = pub[o + 3] * (queda == 1.0f ? q : (float) Math.pow(q, queda));
            float wp = pub[o + 3] * (queda == 1.0f ? qp : (float) Math.pow(qp, queda));
            float cone = pub[o + 6];
            if (cone > -1.5f && dist > 1.0e-3f) {
                float c = (dx * pub[o + 4] + dy * pub[o + 5]) / dist;
                float s = Math.max(0.0f, Math.min(1.0f, (c - (cone - 0.04f)) / 0.10f));
                float kc = s * s * (3.0f - 2.0f * s);
                w *= kc;
                wp *= kc;
            }
            if (w < 0.002f) {
                continue;
            }
            soma += w;
            float alcance = raio + 1.5f;
            float ex = x - pub[o + 8];
            float ey = y - pub[o + 9];
            boolean dono = veiculo >= 0 ? (int) pub[o + 14] == veiculo : pub[o + 10] > 0.0f && ex * ex + ey * ey <= pub[o + 10] * pub[o + 10];
            if (!dono && d2 <= alcance * alcance && d2 <= pub[o + 11] && (!SMBShadowEstado.manchaDesenhada() || desenhado(gen, camada, x, y))) {
                sel += wp * pub[o + 7];
            }
        }
        if (sel <= 0.0f || soma <= 0.0f) {
            return 0.0f;
        }
        float parte = Math.max(t - amb, 0.0f) / soma;
        if (cont > casadas) {
            parte = Math.min(parte, 1.0f);
        }
        return Math.min(forca * sel * parte, t - amb) / Math.max(t, 1.0e-3f);
    }

    private static boolean desenhado(int gen, int camada, float x, float y) {
        if (camada < 0 || camada >= SMBShadowLuzesGL.VAGAS) {
            return false;
        }
        int s = (gen & 1) * SMBShadowLuzesGL.VAGAS + camada;
        int base = s * CORPOS_PUB * 2;
        for (int i = 0; i < pubCorposN[s]; i++) {
            float dx = x - pubCorpos[base + i * 2];
            float dy = y - pubCorpos[base + i * 2 + 1];
            if (dx * dx + dy * dy <= PERTO_DO_DESENHADO * PERTO_DO_DESENHADO) {
                return true;
            }
        }
        return false;
    }

    private static boolean visto(int idx, int x, int y) {
        int a = dadosA[idx];
        return geracaoCel[idx] == geracao && ((a >>> 28) & 3) == ((x >> 8) & 3) && ((a >>> 30) & 3) == ((y >> 8) & 3);
    }

    private static boolean dentro(float[] l, int n, float x, float y) {
        for (int i = 0; i < n; i++) {
            int o = i * LUZ_FLOATS;
            float dx = x - l[o];
            float dy = y - l[o + 1];
            float raio = l[o + 4] + 1.0f;
            if (dx * dx + dy * dy <= raio * raio) {
                return true;
            }
        }
        return false;
    }

    private static void varrer(SMBShadowRetrato r, IsoCell celula, int nivel) {
        if (r.nLuzes == 0) {
            return;
        }
        long t0 = SMBShadowMedidor.ligado() ? System.nanoTime() : 0L;
        float[] l = r.luzes;
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        for (int i = 0; i < r.nLuzes; i++) {
            int o = i * LUZ_FLOATS;
            x0 = Math.min(x0, (int) Math.floor(l[o] - l[o + 4] - 1.0f));
            y0 = Math.min(y0, (int) Math.floor(l[o + 1] - l[o + 4] - 1.0f));
            x1 = Math.max(x1, (int) Math.ceil(l[o] + l[o + 4] + 1.0f));
            y1 = Math.max(y1, (int) Math.ceil(l[o + 1] + l[o + 4] + 1.0f));
        }
        int cx = (int) Math.floor(r.camX);
        int cy = (int) Math.floor(r.camY);
        x0 = Math.max(x0, cx - 96);
        y0 = Math.max(y0, cy - 96);
        x1 = Math.min(x1, cx + 96);
        y1 = Math.min(y1, cy + 96);
        if (x1 < x0 || y1 < y0) {
            return;
        }
        if (varZ != nivel || varX < x0 || varX > x1 || varY < y0 || varY > y1) {
            varX = x0;
            varY = y0;
            varZ = nivel;
        }
        int assinatura = x0 * 31 + y0 * 17 + x1 * 13 + y1 * 7 + nivel + geracao * 101;
        if (assinatura == varAssinatura && varPausa > 0) {
            varPausa--;
            return;
        }
        varAssinatura = assinatura;
        int lidos = 0;
        int passos = 0;
        int area = (x1 - x0 + 1) * (y1 - y0 + 1);
        int limite = Math.min(area, 4096);
        while (lidos < ORCAMENTO_VARREDURA && passos < limite) {
            passos++;
            int idx = ((nivel & 7) << 16) | ((varY & 255) << 8) | (varX & 255);
            if (!visto(idx, varX, varY) && dentro(l, r.nLuzes, varX + 0.5f, varY + 0.5f)) {
                IsoGridSquare sq = celula.getGridSquare(varX, varY, nivel);
                IsoGridSquare.ILighting li = sq == null ? null : sq.lighting[0];
                if (li != null) {
                    li.lightInfo();
                    if (!visto(idx, varX, varY)) {
                        registrar(sq, li.lightverts(0), li.resultLightCount(), null, li, li.bCouldSee());
                        varridos++;
                    }
                    lidos++;
                } else {
                    dadosA[idx] = (((varX >> 8) & 3) << 28) | (((varY >> 8) & 3) << 30);
                    geracaoCel[idx] = geracao;
                }
            }
            varX++;
            if (varX > x1) {
                varX = x0;
                varY++;
                if (varY > y1) {
                    varY = y0;
                    if (lidosPasse == 0) {
                        varPausa = 30;
                    }
                    lidosPasse = 0;
                }
            }
        }
        lidosPasse += lidos;
        if (t0 != 0L) {
            nanosVarredura += System.nanoTime() - t0;
        }
    }

    private static int mistura(int id) {
        int h = id * 0x9E3779B1;
        return (h ^ (h >>> 15)) & (TABELA - 1);
    }

    static int codigo(int id) {
        if (id == 0) {
            return 0;
        }
        long selo = TABELA_TRAVA.tryOptimisticRead();
        if (selo != 0L) {
            int c = procurar(id);
            if (c != 0 && TABELA_TRAVA.validate(selo)) {
                if (codVisto[c] != quadro) {
                    codVisto[c] = quadro;
                }
                return c;
            }
        }
        long escrita = TABELA_TRAVA.writeLock();
        try {
            return codigoTravado(id);
        } finally {
            TABELA_TRAVA.unlockWrite(escrita);
        }
    }

    private static int procurar(int id) {
        int h = mistura(id);
        for (int passo = 0; passo < TABELA; passo++) {
            int t = tabId[h];
            if (t == 0) {
                return 0;
            }
            if (t == id) {
                int c = tabCod[h];
                return c > 0 && c < 256 ? c : 0;
            }
            h = (h + 1) & (TABELA - 1);
        }
        return 0;
    }

    private static int codigoTravado(int id) {
        if (id == 0) {
            return 0;
        }
        int h = mistura(id);
        while (tabId[h] != 0) {
            if (tabId[h] == id) {
                int c = tabCod[h];
                codVisto[c] = quadro;
                return c;
            }
            h = (h + 1) & (TABELA - 1);
        }
        int c = codigoLivre();
        if (codId[c] != 0) {
            remover(codId[c]);
            codigosTrocados++;
            h = mistura(id);
            while (tabId[h] != 0) {
                h = (h + 1) & (TABELA - 1);
            }
        }
        codId[c] = id;
        codVisto[c] = quadro;
        tabId[h] = id;
        tabCod[h] = c;
        return c;
    }

    private static int codigoLivre() {
        for (int i = 0; i < 255; i++) {
            int c = 1 + (proximoCodigo - 1 + i) % 255;
            if (codId[c] == 0) {
                proximoCodigo = 1 + c % 255;
                return c;
            }
        }
        int velho = 1;
        for (int c = 2; c < 256; c++) {
            if (quadro - codVisto[c] > quadro - codVisto[velho]) {
                velho = c;
            }
        }
        return velho;
    }

    private static void remover(int id) {
        int h = mistura(id);
        while (tabId[h] != id) {
            if (tabId[h] == 0) {
                return;
            }
            h = (h + 1) & (TABELA - 1);
        }
        tabId[h] = 0;
        int j = (h + 1) & (TABELA - 1);
        while (tabId[j] != 0) {
            int k = tabId[j];
            int c = tabCod[j];
            tabId[j] = 0;
            int novo = mistura(k);
            while (tabId[novo] != 0) {
                novo = (novo + 1) & (TABELA - 1);
            }
            tabId[novo] = k;
            tabCod[novo] = c;
            j = (j + 1) & (TABELA - 1);
        }
    }

    static void copiar(SMBShadowRetrato r) {
        quadro++;
        if (pedirReenvio) {
            pedirReenvio = false;
            geracao++;
        }
        r.nLuzes = 0;
        r.nRegistros = 0;
        candidatasQuadro = 0;
        postesQuadro = 0;
        tochasQuadro = 0;
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null) {
            return;
        }
        double meiaU = r.telaLargura * r.zoom / 128.0 + 2.0;
        double meiaV = r.telaAltura * r.zoom / 64.0 + 4.0;
        double cu = r.camX - r.camY;
        double cv = r.camX + r.camY;
        int nivel = (int) Math.floor(r.camZ);
        List<IsoLightSource> postes = celula.getLamppostPositions();
        for (int i = 0; i < postes.size() && r.nLuzes < MAX_LUZES; i++) {
            IsoLightSource l = postes.get(i);
            if (l == null || l.id == 0 || !l.activeJni || l.life != -1 || Math.abs(l.z - nivel) > 1) {
                continue;
            }
            postesQuadro++;
            float raio = Math.min(l.radius, 20);
            if (!naTela(l.x + 0.5, l.y + 0.5, raio, cu, cv, meiaU, meiaV)) {
                continue;
            }
            int t = tipo(l, celula);
            int nz = l.z;
            if (t == POSTE && nz > 0) {
                IsoGridSquare alto = celula.getGridSquare(l.x, l.y, nz);
                if (alto == null || !alto.TreatAsSolidFloor()) {
                    nz--;
                }
            }
            int s = tipoSlot(l.id);
            float px = l.x + 0.5f + (tipoId[s] == l.id ? tipoDx[s] : 0.0f);
            float py = l.y + 0.5f + (tipoId[s] == l.id ? tipoDy[s] : 0.0f);
            float r0 = Math.min(1.0f, l.rJni * 2.0f);
            float g0 = Math.min(1.0f, l.gJni * 2.0f);
            float b0 = Math.min(1.0f, l.bJni * 2.0f);
            gravar(r, px, py, nz, ALTURA[t], raio, r0, g0, b0, 0.0f, 0.0f, -2.0f, codigo(l.id), 0, t, l.id, 0.0f, 0.0f, 0.0f, -1);
        }
        List<IsoGameCharacter.TorchInfo> tochas = tochas();
        if (tochas != null) {
            int n = tochas.size();
            for (int i = 0; i < n && r.nLuzes < MAX_LUZES; i++) {
                IsoGameCharacter.TorchInfo ti;
                try {
                    ti = tochas.get(i);
                } catch (IndexOutOfBoundsException fora) {
                    break;
                }
                if (ti == null || ti.id == 0 || Math.abs((int) Math.floor(ti.z) - nivel) > 1) {
                    continue;
                }
                tochasQuadro++;
                float raio = Math.max(1.0f, Math.min(ti.id >= 4096 ? RAIO_FAROL : 30.0f, ti.dist));
                if (!naTela(ti.x, ti.y, raio, cu, cv, meiaU, meiaV)) {
                    continue;
                }
                gravarTocha(r, ti.id, ti.x, ti.y, ti.z, ti.angleX, ti.angleY, ti.strength, ti.cone, ti.dot, ti.r, ti.g, ti.b, raio,
                        ti.id >= 4096 ? -1 : veiculoDoDono(ti.id));
            }
        }
        candidatasQuadro = r.nLuzes;
        varrer(r, celula, nivel);
        int cap = Math.min(MAX_REGISTROS, r.registros.length / REG_INTS);
        int[] reg = r.registros;
        int k = recolher(reg, cap);
        r.nRegistros = k;
        registrosQuadro = k;
    }

    private static boolean naTela(double x, double y, double raio, double cu, double cv, double meiaU, double meiaV) {
        double du = Math.abs((x - y) - cu);
        double dv = Math.abs((x + y) - cv);
        return du < meiaU + 1.5 * raio && dv < meiaV + 1.5 * raio;
    }

    private static int parDoVeiculo(SMBShadowRetrato r, int veiculo, float dx, float dy) {
        float[] l = r.luzes;
        for (int i = 0; i < r.nLuzes; i++) {
            int o = i * LUZ_FLOATS;
            if ((int) l[o + 13] == FAROL && (int) l[o + 14] == 4096 + veiculo * 10 && l[o + 12] == 0.0f
                    && l[o + 8] * dx + l[o + 9] * dy > 0.9f) {
                return i;
            }
        }
        return -1;
    }

    static void gravarTocha(SMBShadowRetrato r, int id, float x, float y, float z, float ax, float ay, float forcaTocha, boolean comCone,
            float dot, float cr, float cg, float cb, float raio, int veiculoDono) {
        float dx = ax;
        float dy = ay;
        float dn = (float) Math.sqrt(dx * dx + dy * dy);
        if (dn > 1.0e-4f) {
            dx /= dn;
            dy /= dn;
        } else {
            dx = 0.0f;
            dy = 1.0f;
        }
        float forca = Math.max(0.0f, Math.min(2.0f, forcaTocha));
        float cone = comCone ? Math.max(-1.0f, Math.min(0.999f, dot)) : -2.0f;
        int nz = (int) Math.floor(z + 0.25f);
        double sobe = Math.max(0.0, z - nz) * SMBShadowConta.ANDAR;
        if (id >= 4096) {
            int veiculo = (id - 4096) / 10;
            int par = parDoVeiculo(r, veiculo, dx, dy);
            if (par >= 0) {
                juntar(r, par, x, y, cr * forca, cg * forca, cb * forca, codigo(id));
                return;
            }
            gravar(r, x, y, nz, ALTURA[FAROL] + sobe, raio, cr * forca, cg * forca, cb * forca,
                    dx, dy, cone, codigo(id), 0, FAROL, 4096 + veiculo * 10, 0.0f, 0.0f, 0.0f, veiculo);
            return;
        }
        boolean propria = Math.abs(x - r.camX) < 0.5f && Math.abs(y - r.camY) < 0.5f;
        if (propria && !SMBShadowEstado.lanternaDono()) {
            return;
        }
        gravar(r, x + dx * 0.3f, y + dy * 0.3f, nz, ALTURA[LANTERNA] + sobe, raio,
                cr * forca, cg * forca, cb * forca, dx, dy, cone, codigo(id), 0, LANTERNA, id, x, y, 0.45f, veiculoDono);
    }

    private static int veiculoDoDono(int id) {
        int k = (id - 1) >> 2;
        IsoPlayer dono = null;
        if (GameClient.client) {
            int online = k - 1;
            if (online >= 0 && online < 32768) {
                if (online >= chaveJogador.length) {
                    chaveJogador = java.util.Arrays.copyOf(chaveJogador, Math.max(online + 1, chaveJogador.length * 2));
                }
                Short chave = chaveJogador[online];
                if (chave == null) {
                    chave = (short) online;
                    chaveJogador[online] = chave;
                }
                dono = GameClient.IDToPlayerMap.get(chave);
            }
        } else if (k >= 0 && k < IsoPlayer.players.length) {
            dono = IsoPlayer.players[k];
        }
        BaseVehicle v = dono == null ? null : dono.getVehicle();
        return v == null ? -1 : v.vehicleId;
    }

    private static void juntar(SMBShadowRetrato r, int i, float x, float y, float cr, float cg, float cb, int cod) {
        float[] l = r.luzes;
        int o = i * LUZ_FLOATS;
        l[o] = (l[o] + x) * 0.5f;
        l[o + 1] = (l[o + 1] + y) * 0.5f;
        l[o + 5] += cr;
        l[o + 6] += cg;
        l[o + 7] += cb;
        l[o + 12] = cod;
    }

    private static void gravar(SMBShadowRetrato r, float x, float y, int nz, double altura, float raio, float cr, float cg, float cb,
            float dx, float dy, float cone, int cod1, int cod2, int tipo, int chave, float exX, float exY, float exRaio, int exVeiculo) {
        float[] l = r.luzes;
        int o = r.nLuzes * LUZ_FLOATS;
        double piso = nz * SMBShadowConta.ANDAR;
        l[o] = x;
        l[o + 1] = y;
        l[o + 2] = (float) (piso + altura);
        l[o + 3] = (float) piso;
        l[o + 4] = raio;
        l[o + 5] = cr;
        l[o + 6] = cg;
        l[o + 7] = cb;
        l[o + 8] = dx;
        l[o + 9] = dy;
        l[o + 10] = cone;
        l[o + 11] = cod1;
        l[o + 12] = cod2;
        l[o + 13] = tipo;
        l[o + 14] = chave;
        l[o + 15] = exX;
        l[o + 16] = exY;
        l[o + 17] = exRaio;
        l[o + 18] = exVeiculo + 1;
        l[o + 19] = nz;
        r.nLuzes++;
    }

    private static int tipoSlot(int id) {
        return mistura(id) & (TIPOS - 1);
    }

    private static int tipo(IsoLightSource l, IsoCell celula) {
        int s = tipoSlot(l.id);
        if (tipoId[s] == l.id && tipoValor[s] != 0) {
            return tipoValor[s];
        }
        float dx = 0.0f;
        float dy = 0.0f;
        int t = GENERICO;
        if (!l.switches.isEmpty()) {
            IsoLightSwitch chave = l.switches.get(0);
            t = LUMINARIA;
            IsoSprite sp = chave.getSprite();
            PropertyContainer p = sp == null ? null : sp.getProperties();
            if (chave.streetLight) {
                t = POSTE;
            } else if (p != null && p.has(IsoFlagType.attachedN)) {
                t = PAREDE;
                dy = -0.35f;
            } else if (p != null && p.has(IsoFlagType.attachedW)) {
                t = PAREDE;
                dx = -0.35f;
            } else if (p != null && p.has(IsoFlagType.attachedS)) {
                t = PAREDE;
                dy = 0.35f;
            } else if (p != null && p.has(IsoFlagType.attachedE)) {
                t = PAREDE;
                dx = 0.35f;
            }
        } else if (fixo(l.x, l.y, l.z) != 0) {
            t = fixo(l.x, l.y, l.z);
        } else {
            IsoGridSquare sq = celula.getGridSquare(l.x, l.y, l.z);
            if (sq != null) {
                List<IsoObject> objetos = sq.getObjects();
                for (int i = 0; i < objetos.size(); i++) {
                    IsoObject o = objetos.get(i);
                    if (o instanceof IsoFire) {
                        t = FOGO;
                        break;
                    }
                    if (o instanceof IsoFireplace) {
                        t = LAREIRA;
                        break;
                    }
                    if (o instanceof IsoTelevision) {
                        t = TV;
                        break;
                    }
                    if (o instanceof IsoLightSwitch ls && ls.streetLight) {
                        t = POSTE;
                        break;
                    }
                    IsoSprite sp = o.getSprite();
                    if (sp != null && sp.getProperties().has("streetlight")) {
                        t = POSTE;
                        break;
                    }
                }
            }
        }
        tipoId[s] = l.id;
        tipoValor[s] = t;
        tipoDx[s] = dx;
        tipoDy[s] = dy;
        return t;
    }

    private static int fixo(int x, int y, int z) {
        for (int i = 0; i < nFixos; i++) {
            if (fixoX[i] == x && fixoY[i] == y && fixoZ[i] == z) {
                return fixoTipo[i];
            }
        }
        return 0;
    }

    static void fixarTipo(String valor) {
        String[] e = valor.split(",");
        if (e.length != 4) {
            throw new IllegalArgumentException("luztipo=x,y,z,tipo");
        }
        int t = switch (e[3].trim().toLowerCase(Locale.ROOT)) {
            case "poste" -> POSTE;
            case "parede" -> PAREDE;
            case "luminaria" -> LUMINARIA;
            case "fogo" -> FOGO;
            default -> GENERICO;
        };
        int i = nFixos < fixoX.length ? nFixos++ : fixoX.length - 1;
        fixoX[i] = Integer.parseInt(e[0].trim());
        fixoY[i] = Integer.parseInt(e[1].trim());
        fixoZ[i] = Integer.parseInt(e[2].trim());
        fixoTipo[i] = t;
        java.util.Arrays.fill(tipoValor, 0);
    }

    @SuppressWarnings("unchecked")
    private static List<IsoGameCharacter.TorchInfo> tochas() {
        if (!campoTentado) {
            campoTentado = true;
            try {
                Field f = LightingJNI.class.getDeclaredField("torches");
                f.setAccessible(true);
                campoTochas = f;
            } catch (ReflectiveOperationException | RuntimeException falha) {
                campoTochas = null;
                SMBShadowEstado.recusar("luzes_sem_tochas");
            }
        }
        if (campoTochas == null) {
            return null;
        }
        try {
            return (List<IsoGameCharacter.TorchInfo>) campoTochas.get(null);
        } catch (ReflectiveOperationException | RuntimeException falha) {
            return null;
        }
    }

    static float ambienteJogo(int jogador) {
        RenderSettings rs = RenderSettings.getInstance();
        return rs == null ? 0.2f : rs.getAmbientForPlayer(jogador);
    }

    static void zerarMedidas() {
        nanosGancho = 0L;
        chamadas.reset();
        nanosVarredura = 0L;
    }

    static String texto() {
        return String.format(Locale.ROOT, "armado%s:candidatas%d:postes%d:tochas%d:chamadas%d:gravados%d:varridos%d:descartados%d:fila%d:registrosQuadro%d:ganchoQuadradoTotalUs%.1f:varreduraTotalUs%.1f:codigosTrocados%d:geracao%d:manchasCedidas%d:manchasInteiras%d",
                armado, candidatasQuadro, postesQuadro, tochasQuadro, chamadas.sum(), gravados.sum(), varridos, descartados, pendentes(), registrosQuadro, nanosGancho / 1000.0,
                nanosVarredura / 1000.0, codigosTrocados, geracao, manchasCedidas, manchasInteiras);
    }

    static String diagnostico(int x, int y, int z, int raio) {
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null) {
            return "sem_celula";
        }
        StringBuilder s = new StringBuilder(4096);
        RenderSettings rs = RenderSettings.getInstance();
        RenderSettings.PlayerRenderSettings p = rs == null ? null : rs.getPlayerSettings(0);
        if (p != null) {
            s.append(String.format(Locale.ROOT, "amb=%.4f:night=%.4f:rmod=%.4f:gmod=%.4f:bmod=%.4f", p.getAmbient(), p.getNight(), p.getRmod(),
                    p.getGmod(), p.getBmod()));
        }
        List<IsoLightSource> postes = celula.getLamppostPositions();
        for (int i = 0; i < postes.size(); i++) {
            IsoLightSource l = postes.get(i);
            if (l != null && Math.abs(l.x - x) <= 40 && Math.abs(l.y - y) <= 40) {
                s.append(String.format(Locale.ROOT, ";luz=%d@%d,%d,%d:r%d:c%.3f,%.3f,%.3f:ativa%s:vida%d:tipo%d", l.id, l.x, l.y, l.z, l.radius, l.r, l.g, l.b,
                        l.activeJni, l.life, tipo(l, celula)));
            }
        }
        List<IsoGameCharacter.TorchInfo> t = tochas();
        if (t != null) {
            for (int i = 0; i < t.size(); i++) {
                IsoGameCharacter.TorchInfo ti = t.get(i);
                s.append(String.format(Locale.ROOT, ";tocha=%d@%.2f,%.2f,%.2f:dir%.2f,%.2f:dist%.1f:forca%.2f:cone%s:dot%.3f:foco%d:c%.2f,%.2f,%.2f", ti.id, ti.x, ti.y,
                        ti.z, ti.angleX, ti.angleY, ti.dist, ti.strength, ti.cone, ti.dot, ti.focusing, ti.r, ti.g, ti.b));
            }
        }
        IsoLightSource alvo = null;
        for (int i = 0; i < postes.size(); i++) {
            IsoLightSource l = postes.get(i);
            if (l != null && l.x == x && l.y == y && l.z == z) {
                alvo = l;
            }
        }
        if (alvo != null) {
            int extCom = 0;
            int extSem = 0;
            int intCom = 0;
            int intSem = 0;
            int maiorLista = 0;
            int r0 = Math.min(20, alvo.radius);
            for (int dy = -r0; dy <= r0; dy++) {
                for (int dx = -r0; dx <= r0; dx++) {
                    if (dx * dx + dy * dy > r0 * r0) {
                        continue;
                    }
                    IsoGridSquare sq = celula.getGridSquare(x + dx, y + dy, z);
                    if (sq == null || sq.lighting[0] == null) {
                        continue;
                    }
                    IsoGridSquare.ILighting li = sq.lighting[0];
                    li.lightInfo();
                    int n = li.resultLightCount();
                    maiorLista = Math.max(maiorLista, n);
                    boolean tem = false;
                    for (int i = 0; i < n; i++) {
                        if (li.getResultLight(i).id == alvo.id) {
                            tem = true;
                        }
                    }
                    boolean ext = sq.getRoomID() == -1L;
                    if (ext) {
                        if (tem) {
                            extCom++;
                        } else {
                            extSem++;
                        }
                    } else if (tem) {
                        intCom++;
                    } else {
                        intSem++;
                    }
                }
            }
            s.append(String.format(Locale.ROOT, ";alcance=id%d:extCom%d:extSem%d:intCom%d:intSem%d:maiorLista%d", alvo.id, extCom, extSem, intCom, intSem, maiorLista));
        }
        for (int d = -raio - 2; d <= raio + 2; d++) {
            IsoGridSquare sq = celula.getGridSquare(x + d, y, z);
            if (sq == null || sq.lighting[0] == null) {
                continue;
            }
            IsoGridSquare.ILighting li = sq.lighting[0];
            ColorInfo c = li.lightInfo();
            int v0 = li.lightverts(0);
            int v2 = li.lightverts(2);
            s.append(String.format(Locale.ROOT, ";q%d=%.4f,%.4f,%.4f:n%d:ext%s:v0_%d,%d,%d:v2_%d,%d,%d", d, c.r, c.g, c.b, li.resultLightCount(), sq.getRoomID() == -1L,
                    v0 & 255, (v0 >>> 8) & 255, (v0 >>> 16) & 255, v2 & 255, (v2 >>> 8) & 255, (v2 >>> 16) & 255));
            for (int i = 0; i < li.resultLightCount(); i++) {
                IsoGridSquare.ResultLight rl = li.getResultLight(i);
                s.append(String.format(Locale.ROOT, ":%d@%d,%d:r%d:f%d:c%.2f,%.2f,%.2f", rl.id, rl.x, rl.y, rl.radius, rl.flags, rl.r, rl.g, rl.b));
            }
        }
        return s.toString();
    }
}
