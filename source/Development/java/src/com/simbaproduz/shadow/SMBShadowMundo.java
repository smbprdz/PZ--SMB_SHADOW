package com.simbaproduz.shadow;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import zombie.core.properties.PropertyContainer;
import zombie.core.textures.Texture;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunk;
import zombie.iso.IsoChunkMap;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoMovingObject;
import zombie.iso.IsoObject;
import zombie.iso.IsoTreeJumbo;
import zombie.iso.IsoWorld;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.core.Core;
import zombie.iso.objects.IsoTree;
import zombie.iso.objects.ObjectRenderEffects;
import zombie.iso.sprite.IsoSpriteInstance;
import zombie.iso.objects.IsoWorldInventoryObject;
import zombie.iso.sprite.IsoSprite;
import zombie.iso.sprite.IsoSpriteManager;

final class SMBShadowMundo {
    private static final long ORCAMENTO_NS = 300_000L;
    private static final int ALTURA_PROJETOR = 2;
    private static final int ALTURA_ARVORE = 6;
    static final int VENTOS = 64;
    private static final java.util.IdentityHashMap<ObjectRenderEffects, Integer> VENTO_INDICE = new java.util.IdentityHashMap<>();
    private static final ObjectRenderEffects[] VENTO_LISTA = new ObjectRenderEffects[VENTOS];
    private static int nVentos = 1;
    private static final Map<Long, Entrada> CACHE = new HashMap<>();
    private static final List<Entrada> NECESSARIAS = new ArrayList<>();
    private static final List<Entrada> FILA = new ArrayList<>();
    private static long versao;
    private static boolean mudou = true;
    private static SMBShadowCena cena = new SMBShadowCena(0L, new SMBShadowCena.Nivel[0], 0, 0);
    private static int geracaoVista = -1;
    private static long assinaturaNecessarias;
    private static final double[] CAIXA = new double[4];
    private static final int[] SEM_VAOS = new int[0];
    private static long chaveVista = Long.MIN_VALUE;
    private static int quadrosSemVarrer;
    private static boolean pendentes = true;
    private static int quadrosSemPublicar;
    private static final int CEU_ABERTO = 1;
    private static final int CEU_COBERTO = 2;
    private static final int CEU_COMODO = 3;
    private static int ronda;

    private static final class Entrada {
        final int wx;
        final int wy;
        WeakReference<IsoChunk> chunk;
        int nivelMin;
        int nivelMax;
        SMBShadowCena.Nivel[] niveis;
        boolean[] sujo;
        int distancia;

        Entrada(int wx, int wy) {
            this.wx = wx;
            this.wy = wy;
        }

        boolean pendente() {
            if (niveis == null) {
                return true;
            }
            for (boolean s : sujo) {
                if (s) {
                    return true;
                }
            }
            return false;
        }
    }

    private SMBShadowMundo() {
    }

    static void limpar() {
        CACHE.clear();
        NECESSARIAS.clear();
        FILA.clear();
        SMBShadowInvalidacao.limpar();
        VENTO_INDICE.clear();
        java.util.Arrays.fill(VENTO_LISTA, null);
        nVentos = 1;
        mudou = true;
        versao++;
        cena = new SMBShadowCena(versao, new SMBShadowCena.Nivel[0], 0, 0);
    }


    static SMBShadowCena atualizar(SMBShadowRetrato r) {
        if (geracaoVista != r.geracao) {
            geracaoVista = r.geracao;
            limpar();
        }
        boolean houveEventos = drenarInvalidacoes() | reconferirCeu();
        long chave = chaveDaVista(r);
        quadrosSemVarrer++;
        if (!houveEventos && !pendentes && chave == chaveVista && quadrosSemVarrer < 30) {
            return cena;
        }
        chaveVista = chave;
        quadrosSemVarrer = 0;
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null) {
            return cena;
        }
        IsoChunkMap mapa = celula.chunkMap[r.jogador];
        if (mapa == null) {
            return cena;
        }
        double[] caixa = caixaNecessaria(r);
        int cx0 = (int) Math.floor(caixa[0] / 8.0) - 1;
        int cy0 = (int) Math.floor(caixa[1] / 8.0) - 1;
        int cx1 = (int) Math.floor(caixa[2] / 8.0) + 1;
        int cy1 = (int) Math.floor(caixa[3] / 8.0) + 1;
        long assinatura = 1469598103934665603L;
        NECESSARIAS.clear();
        int camWx = (int) Math.floor(r.camX / 8.0f);
        int camWy = (int) Math.floor(r.camY / 8.0f);
        for (int wy = cy0; wy <= cy1; wy++) {
            for (int wx = cx0; wx <= cx1; wx++) {
                IsoChunk chunk = mapa.getChunkForGridSquare(wx * 8, wy * 8);
                if (chunk == null || chunk.wx != wx || chunk.wy != wy || chunk.lightingNeverDone[r.jogador]) {
                    continue;
                }
                long chaveChunk = chave(wx, wy);
                Entrada e = CACHE.get(chaveChunk);
                if (e == null) {
                    e = new Entrada(wx, wy);
                    CACHE.put(chaveChunk, e);
                }
                IsoChunk antigo = e.chunk == null ? null : e.chunk.get();
                if (antigo != chunk || e.nivelMin != chunk.minLevel || e.nivelMax != chunk.maxLevel) {
                    e.chunk = new WeakReference<>(chunk);
                    e.nivelMin = chunk.minLevel;
                    e.nivelMax = chunk.maxLevel;
                    e.niveis = null;
                    e.sujo = new boolean[Math.max(1, chunk.maxLevel - chunk.minLevel + 1)];
                    mudou = true;
                }
                e.distancia = Math.abs(wx - camWx) + Math.abs(wy - camWy);
                NECESSARIAS.add(e);
                assinatura = (assinatura ^ chaveChunk) * 1099511628211L;
            }
        }
        if (assinatura != assinaturaNecessarias) {
            assinaturaNecessarias = assinatura;
            mudou = true;
        }
        coletarComOrcamento();
        if (CACHE.size() > NECESSARIAS.size() * 3 + 256) {
            podar();
        }
        quadrosSemPublicar++;
        if (mudou && (!pendentes || quadrosSemPublicar >= 30)) {
            mudou = false;
            quadrosSemPublicar = 0;
            versao++;
            cena = montarCena();
        }
        return cena;
    }

    private static long chaveDaVista(SMBShadowRetrato r) {
        long h = 1469598103934665603L;
        h = (h ^ r.cwx) * 1099511628211L;
        h = (h ^ r.cwy) * 1099511628211L;
        h = (h ^ Double.doubleToLongBits(r.zoom)) * 1099511628211L;
        h = (h ^ Double.doubleToLongBits(r.zoomRegiao)) * 1099511628211L;
        h = (h ^ r.telaLargura) * 1099511628211L;
        h = (h ^ r.telaAltura) * 1099511628211L;
        h = (h ^ Double.doubleToLongBits(r.sombraLeste)) * 1099511628211L;
        h = (h ^ Double.doubleToLongBits(r.sombraSul)) * 1099511628211L;
        h = (h ^ r.nivelMin) * 1099511628211L;
        h = (h ^ r.nivelMax) * 1099511628211L;
        h = (h ^ (long) Math.floor(r.offX / 256.0)) * 1099511628211L;
        return (h ^ (long) Math.floor(r.offY / 256.0)) * 1099511628211L;
    }

    private static double[] caixaNecessaria(SMBShadowRetrato r) {
        double x0 = Double.MAX_VALUE;
        double y0 = Double.MAX_VALUE;
        double x1 = -Double.MAX_VALUE;
        double y1 = -Double.MAX_VALUE;
        int zLo = r.nivelMin;
        int zHi = r.nivelMax;
        double zr = Math.max(r.zoom, r.zoomRegiao);
        double ox = r.offX + r.telaLargura * (r.zoom - zr) * 0.5;
        double oy = r.offY + r.telaAltura * (r.zoom - zr) * 0.5;
        for (int i = 0; i < 4; i++) {
            double tx = (i & 1) == 0 ? 0.0 : r.telaLargura;
            double ty = (i & 2) == 0 ? 0.0 : r.telaAltura;
            double d1 = (tx * zr + ox) / 64.0;
            double d2 = (ty * zr + oy) / 32.0;
            for (int k = 0; k < 2; k++) {
                double z = k == 0 ? zLo : zHi + 1;
                double a = d2 + 6.0 * z;
                double x = (a + d1) * 0.5;
                double y = (a - d1) * 0.5;
                x0 = Math.min(x0, x);
                y0 = Math.min(y0, y);
                x1 = Math.max(x1, x);
                y1 = Math.max(y1, y);
            }
        }
        double alcance = Math.max(0, zHi + (SMBShadowEstado.arvores() ? ALTURA_ARVORE : ALTURA_PROJETOR) - zLo);
        double ex = -r.sombraLeste * alcance;
        double ey = -r.sombraSul * alcance;
        if (ex < 0) {
            x0 += ex;
        } else {
            x1 += ex;
        }
        if (ey < 0) {
            y0 += ey;
        } else {
            y1 += ey;
        }
        CAIXA[0] = x0 - 2;
        CAIXA[1] = y0 - 2;
        CAIXA[2] = x1 + 2;
        CAIXA[3] = y1 + 2;
        return CAIXA;
    }

    private static boolean drenarInvalidacoes() {
        boolean houve = false;
        if (SMBShadowInvalidacao.consumirTransbordo()) {
            for (Entrada e : CACHE.values()) {
                e.niveis = null;
            }
            mudou = true;
            houve = true;
        }
        SMBShadowInvalidacao.Evento ev;
        int limite = 20000;
        while (limite-- > 0 && (ev = SMBShadowInvalidacao.proximo()) != null) {
            houve = true;
            if (!(ev.chunk() instanceof IsoChunk chunk)) {
                continue;
            }
            Entrada e = CACHE.get(chave(chunk.wx, chunk.wy));
            if (e == null || e.niveis == null) {
                continue;
            }
            if (ev.nivel() == SMBShadowInvalidacao.TODOS_OS_NIVEIS) {
                java.util.Arrays.fill(e.sujo, true);
            } else {
                int i = ev.nivel() - e.nivelMin;
                if (i >= 0 && i < e.sujo.length) {
                    e.sujo[i] = true;
                }
            }
        }
        return houve;
    }

    private static boolean reconferirCeu() {
        int n = NECESSARIAS.size();
        if (n == 0) {
            return false;
        }
        ronda = (ronda + 1) % n;
        Entrada e = NECESSARIAS.get(ronda);
        IsoChunk chunk = e.chunk == null ? null : e.chunk.get();
        if (chunk == null || e.niveis == null || chunk.wx != e.wx || chunk.wy != e.wy) {
            return false;
        }
        boolean outro = false;
        for (int i = 0; i < e.niveis.length; i++) {
            if (!e.sujo[i] && e.niveis[i] != null && ceuMudou(chunk, e.niveis[i])) {
                e.sujo[i] = true;
                outro = true;
            }
        }
        return outro;
    }

    private static boolean ceuMudou(IsoChunk chunk, SMBShadowCena.Nivel n) {
        long exterior = 0L;
        long comodo = 0L;
        long coberto = 0L;
        for (int i = 0; i < 64; i++) {
            IsoGridSquare sq = chunk.getGridSquare(i & 7, i >> 3, n.z());
            int ceu = sq == null ? 0 : ceu(sq);
            exterior |= ceu == CEU_ABERTO || ceu == CEU_COBERTO ? 1L << i : 0L;
            coberto |= ceu == CEU_COBERTO ? 1L << i : 0L;
            comodo |= ceu == CEU_COMODO ? 1L << i : 0L;
        }
        return exterior != n.exterior() || comodo != n.comodo() || coberto != n.coberto();
    }

    private static int ceu(IsoGridSquare sq) {
        return sq.getFloor() == null ? 0 : !recebeCeu(sq) ? CEU_COMODO : sq.isOutside() ? CEU_ABERTO : CEU_COBERTO;
    }

    private static void coletarComOrcamento() {
        FILA.clear();
        for (Entrada e : NECESSARIAS) {
            if (e.pendente()) {
                FILA.add(e);
            }
        }
        pendentes = !FILA.isEmpty();
        if (FILA.isEmpty()) {
            return;
        }
        FILA.sort((a, b) -> Integer.compare(a.distancia, b.distancia));
        long inicio = System.nanoTime();
        int feitos = 0;
        int entradas = 0;
        for (Entrada e : FILA) {
            if (feitos > 0 && System.nanoTime() - inicio > ORCAMENTO_NS) {
                break;
            }
            entradas++;
            IsoChunk chunk = e.chunk == null ? null : e.chunk.get();
            if (chunk == null) {
                continue;
            }
            int n = e.nivelMax - e.nivelMin + 1;
            if (e.niveis == null || e.niveis.length != n) {
                e.niveis = new SMBShadowCena.Nivel[n];
                e.sujo = new boolean[n];
                java.util.Arrays.fill(e.sujo, true);
            }
            for (int i = 0; i < n; i++) {
                if (!e.sujo[i]) {
                    continue;
                }
                long t0 = System.nanoTime();
                SMBShadowCena.Nivel antigo = e.niveis[i];
                SMBShadowCena.Nivel novo = coletar(chunk, e.nivelMin + i);
                if (antigo == null || !igual(antigo, novo)) {
                    e.niveis[i] = novo;
                    mudou = true;
                    SMBShadowEstado.chunksAlterados.incrementAndGet();
                }
                if (SMBShadowMedidor.ligado()) {
                    SMBShadowMedidor.somar(SMBShadowMedidor.COLETA, (System.nanoTime() - t0) / 1000.0);
                }
                e.sujo[i] = false;
                feitos++;
                SMBShadowEstado.chunksColetados.incrementAndGet();
            }
        }
        pendentes = entradas < FILA.size();
    }

    private static boolean igual(SMBShadowCena.Nivel a, SMBShadowCena.Nivel b) {
        return a.exterior() == b.exterior() && a.existe() == b.existe() && a.comodo() == b.comodo() && a.coberto() == b.coberto()
                && java.util.Arrays.equals(a.aberturas(), b.aberturas())
                && java.util.Arrays.equals(a.projetores(), b.projetores()) && java.util.Arrays.equals(a.arvores(), b.arvores());
    }

    private static int[] vaos = new int[64];
    private static int nVaos;

    private static void guardarVao(int lx, int ly, int lados) {
        int v = SMBShadowAberturas.empacotar(lx, ly, lados);
        for (int i = 0; i < nVaos; i++) {
            if (vaos[i] == v) {
                return;
            }
        }
        if (nVaos == vaos.length) {
            vaos = java.util.Arrays.copyOf(vaos, nVaos * 2);
        }
        vaos[nVaos++] = v;
    }

    static boolean recebeCeu(IsoGridSquare sq) {
        return sq.getRoomID() == -1L && (sq.isOutside() || !sq.isInARoom());
    }

    private static SMBShadowCena.Nivel coletar(IsoChunk chunk, int z) {
        long exterior = 0L;
        long existe = 0L;
        long comodo = 0L;
        long coberto = 0L;
        nVaos = 0;
        ArrayList<SMBShadowCena.Projetor> lista = new ArrayList<>();
        ArrayList<SMBShadowCena.Arvore> arvores = new ArrayList<>();
        for (int ly = 0; ly < 8; ly++) {
            for (int lx = 0; lx < 8; lx++) {
                IsoGridSquare sq = chunk.getGridSquare(lx, ly, z);
                if (sq == null) {
                    continue;
                }
                long bit = 1L << (ly * 8 + lx);
                existe |= bit;
                int ceu = ceu(sq);
                exterior |= ceu == CEU_ABERTO || ceu == CEU_COBERTO ? bit : 0L;
                coberto |= ceu == CEU_COBERTO ? bit : 0L;
                comodo |= ceu == CEU_COMODO ? bit : 0L;
                List<IsoObject> objetos = sq.getObjects();
                for (int i = 0, m = objetos.size(); i < m; i++) {
                    IsoObject obj = objetos.get(i);
                    if (obj instanceof IsoTree arvore) {
                        arvore(arvore, sq.getX(), sq.getY(), z, arvores);
                    } else {
                        int lados = SMBShadowAberturas.lados(obj);
                        if (lados != 0) {
                            guardarVao(lx, ly, lados);
                        }
                        classificar(obj, sq.getX(), sq.getY(), z, chunk.minLevel, lista, arvores);
                    }
                }
            }
        }
        int[] aberturas = nVaos == 0 ? SEM_VAOS : java.util.Arrays.copyOf(vaos, nVaos);
        return new SMBShadowCena.Nivel(chunk.wx, chunk.wy, z, exterior, existe, comodo, coberto, aberturas,
                lista.toArray(new SMBShadowCena.Projetor[0]), arvores.toArray(new SMBShadowCena.Arvore[0]));
    }

    private static void arvore(IsoTree arvore, int x, int y, int z, List<SMBShadowCena.Arvore> lista) {
        IsoSprite sp = arvore.getSprite();
        if (sp == null) {
            return;
        }
        Texture base = sp.getTextureForCurrentFrame(arvore.getDir(), arvore);
        if (base == null || base.getWidthOrig() <= 0 || base.getHeightOrig() <= 0) {
            return;
        }
        Texture folhas = null;
        float corte = SMBShadowCena.SEM_CORTE;
        ArrayList<IsoSpriteInstance> anexos = arvore.attachedAnimSprite;
        if (anexos != null && !anexos.isEmpty() && anexos.get(0) != null && anexos.get(0).parentSprite != null) {
            folhas = anexos.get(0).parentSprite.getTextureForCurrentFrame(arvore.getDir(), arvore);
            corte = corteDoTronco(anexos.get(0).parentSprite, arvore);
        }
        SMBShadowCena.Mapa tronco = SMBShadowCena.Mapa.sobre(base, 0.0f, 0.0f);
        if (tronco == null) {
            return;
        }
        SMBShadowCena.Mapa copa = folhas == null ? null : SMBShadowCena.Mapa.sobre(folhas, 0.0f, 0.0f);
        int largura = Math.max(base.getWidthOrig(), folhas == null ? 0 : folhas.getWidthOrig());
        int altura = Math.max(base.getHeightOrig(), folhas == null ? 0 : folhas.getHeightOrig());
        lista.add(new SMBShadowCena.Arvore(SMBShadowCena.ARVORE, x, y, z, tronco, copa, largura, altura,
                indiceVento(arvore.getWindRenderEffects()), corte));
    }

    private static float corteDoTronco(IsoSprite folhas, IsoTree arvore) {
        IsoTreeJumbo.TreeDescription d = folhas.name == null ? null : IsoTreeJumbo.Jumbos.get(folhas.name);
        if (d == null || d.trunk() == null) {
            return SMBShadowCena.SEM_CORTE;
        }
        IsoSprite s = IsoSpriteManager.instance.getSprite(d.trunk());
        Texture t = s == null ? null : s.getTextureForCurrentFrame(arvore.getDir(), arvore);
        return t == null || t.getWidthOrig() <= 0 ? SMBShadowCena.SEM_CORTE : t.getOffsetY();
    }

    private static int indiceVento(ObjectRenderEffects efeito) {
        if (efeito == null) {
            return 0;
        }
        Integer i = VENTO_INDICE.get(efeito);
        if (i != null) {
            return i;
        }
        if (nVentos >= VENTOS) {
            return 0;
        }
        int novo = nVentos++;
        VENTO_LISTA[novo] = efeito;
        VENTO_INDICE.put(efeito, novo);
        return novo;
    }

    static void vento(SMBShadowRetrato r) {
        int n = nVentos;
        boolean ligado = Core.getInstance().getOptionDoWindSpriteEffects();
        float[] v = r.vento;
        v[0] = 0.0f;
        for (int i = 1; i < n; i++) {
            ObjectRenderEffects e = VENTO_LISTA[i];
            v[i] = ligado && e != null ? (float) ((e.x1 + e.x2) * 0.5) : 0.0f;
        }
        r.nVento = n;
    }

    static final java.util.concurrent.atomic.AtomicLong VEGETACAO_FORA = new java.util.concurrent.atomic.AtomicLong();
    private static final String[] VEGETACAO_RASTEIRA = {"e_newgrass", "d_plants", "f_flowerbed", "f_bushes", "blends_grassoverlays",
            "d_floorleaves", "vegetation_farming", "vegetation_groundcover", "vegetation_foliage", "vegetation_ornamental"};

    private static boolean vegetacao(IsoSprite sp) {
        String nome = sp.getName();
        if (nome == null) {
            return false;
        }
        for (String prefixo : VEGETACAO_RASTEIRA) {
            if (nome.startsWith(prefixo)) {
                return true;
            }
        }
        return false;
    }

    private static final String[] CERCAS = {"fencing_", "fixtures_doors_fences", "fixtures_railings"};

    private static boolean cerca(IsoSprite sp, PropertyContainer p) {
        return p.get("FenceTypeLow") != null || p.get("FenceTypeHigh") != null
                || p.has(IsoFlagType.HoppableN) || p.has(IsoFlagType.HoppableW)
                || p.has(IsoFlagType.TallHoppableN) || p.has(IsoFlagType.TallHoppableW)
                || comeca(sp.getName(), CERCAS);
    }

    private static boolean vazada(PropertyContainer p) {
        String material = p.get("Material");
        return "MetalWire".equals(material) || "MetalBars".equals(material);
    }

    private static final String[] MOITAS = {"f_bushes", "vegetation_ornamental"};
    private static final String[] CANTEIROS = {"vegetation_farming", "vegetation_gardening", "vegetation_farm_", "vegetation_indoor",
            "vegetation_drying"};
    private static final String[] CAPINS = {"e_newgrass", "d_plants", "f_flowerbed", "vegetation_groundcover"};

    private static int tipoVegetal(IsoSprite sp, PropertyContainer p) {
        String nome = sp.getName();
        if (sp.isBush || comeca(nome, MOITAS)) {
            return SMBShadowCena.MOITA;
        }
        if (comeca(nome, CANTEIROS)) {
            return SMBShadowCena.HORTA;
        }
        if (sp.attachedFloor || nome == null) {
            return -1;
        }
        if (comeca(nome, CAPINS) || p.has(IsoFlagType.canBeRemoved)) {
            return SMBShadowCena.CAPIM;
        }
        return -1;
    }

    private static boolean comeca(String nome, String[] prefixos) {
        if (nome == null) {
            return false;
        }
        for (String prefixo : prefixos) {
            if (nome.startsWith(prefixo)) {
                return true;
            }
        }
        return false;
    }

    static void classificar(IsoObject obj, int x, int y, int z, int nivelMinimo, List<SMBShadowCena.Projetor> lista) {
        classificar(obj, x, y, z, nivelMinimo, lista, null);
    }

    static void classificar(IsoObject obj, int x, int y, int z, int nivelMinimo, List<SMBShadowCena.Projetor> lista,
            List<SMBShadowCena.Arvore> arvores) {
        if (obj == null || obj instanceof IsoTree || obj instanceof IsoMovingObject || obj instanceof IsoWorldInventoryObject) {
            return;
        }
        IsoSprite sp = obj.getSprite();
        if (sp == null) {
            return;
        }
        PropertyContainer p = sp.getProperties();
        if (p == null) {
            return;
        }
        if (!sp.isBush && comeca(sp.getName(), CANTEIROS) && sp.depthTexture != null && !sp.depthTexture.isEmpty()) {
            Texture corCanteiro = sp.getTextureForCurrentFrame(obj.getDir(), obj);
            SMBShadowCena.Mapa mc = SMBShadowCena.Mapa.sobre(corCanteiro, sp.soffX, sp.soffY);
            SMBShadowCena.Mapa mp = mc == null ? null : SMBShadowCena.Mapa.sobre(sp.depthTexture.getTexture(), 0.0f, 0.0f);
            if (mp != null) {
                lista.add(new SMBShadowCena.Projetor(SMBShadowCena.CANTEIRO, x, y, z, mc, mp));
            }
            return;
        }

        boolean vegetal = sp.isBush || p.has(IsoFlagType.vegitation) || p.has(IsoFlagType.canBeRemoved) || vegetacao(sp)
                || (sp.attachedFloor && !cerca(sp, p));
        int tipoPlanta = vegetal ? tipoVegetal(sp, p) : -1;
        if (vegetal && (tipoPlanta >= 0 || !p.has(IsoFlagType.solidfloor))) {
            if (tipoPlanta < 0 || arvores == null) {
                VEGETACAO_FORA.incrementAndGet();
                return;
            }
            Texture t = sp.getTextureForCurrentFrame(obj.getDir(), obj);
            SMBShadowCena.Mapa m = t == null || t.getWidthOrig() <= 0 ? null : SMBShadowCena.Mapa.sobre(t, 0.0f, 0.0f);
            if (m != null) {
                arvores.add(new SMBShadowCena.Arvore(tipoPlanta, x, y, z, m, null, t.getWidthOrig(), t.getHeightOrig(),
                        indiceVento(obj.getWindRenderEffects()), SMBShadowCena.SEM_CORTE));
            }
            return;
        }
        Texture cor = sp.getTextureForCurrentFrame(obj.getDir(), obj);
        SMBShadowCena.Mapa mapaCor = SMBShadowCena.Mapa.sobre(cor, sp.soffX, sp.soffY);
        if (mapaCor == null) {
            return;
        }
        boolean piso = p.has(IsoFlagType.solidfloor) || p.has(IsoFlagType.FloorOverlay) || sp.renderLayer == 1;
        if (piso) {
            if (p.has(IsoFlagType.solidfloor) && z > nivelMinimo) {
                lista.add(new SMBShadowCena.Projetor(SMBShadowCena.PISO, x, y, z, mapaCor, null));
            }
            return;
        }
        boolean ehCerca = cerca(sp, p);
        boolean n = sp.cutN || p.has(IsoFlagType.windowN)
                || (ehCerca && (p.has(IsoFlagType.HoppableN) || p.has(IsoFlagType.TallHoppableN)
                        || p.has(IsoFlagType.WallNTrans) || p.has(IsoFlagType.collideN)));
        boolean w = sp.cutW || p.has(IsoFlagType.windowW)
                || (ehCerca && (p.has(IsoFlagType.HoppableW) || p.has(IsoFlagType.TallHoppableW)
                        || p.has(IsoFlagType.WallWTrans) || p.has(IsoFlagType.collideW)));
        if (n || w) {
            if (n) {
                int tipo = vazada(p) ? SMBShadowCena.VEU_N : ehCerca ? SMBShadowCena.CERCA_N : SMBShadowCena.PAREDE_N;
                lista.add(new SMBShadowCena.Projetor(tipo, x, y, z, mapaCor, null, null, ehCerca));
            }
            if (w) {
                int tipo = vazada(p) ? SMBShadowCena.VEU_W : ehCerca ? SMBShadowCena.CERCA_W : SMBShadowCena.PAREDE_W;
                lista.add(new SMBShadowCena.Projetor(tipo, x, y, z, mapaCor, null, null, ehCerca));
            }
            return;
        }
        if (SMBShadowEstado.paradaNova() && !p.has(IsoFlagType.open) && (p.has(IsoFlagType.doorN) || p.has(IsoFlagType.doorW))) {
            boolean norte = p.has(IsoFlagType.doorN);
            int tipo;
            if (ehCerca && vazada(p)) {
                tipo = norte ? SMBShadowCena.VEU_N : SMBShadowCena.VEU_W;
            } else if (ehCerca) {
                tipo = norte ? SMBShadowCena.CERCA_N : SMBShadowCena.CERCA_W;
            } else {
                tipo = norte ? SMBShadowCena.PAREDE_N : SMBShadowCena.PAREDE_W;
            }
            lista.add(new SMBShadowCena.Projetor(tipo, x, y, z, mapaCor, null, null, ehCerca));
            return;
        }
        if (sp.depthTexture != null && !sp.depthTexture.isEmpty()) {
            SMBShadowCena.Mapa prof = SMBShadowCena.Mapa.sobre(sp.depthTexture.getTexture(), 0.0f, 0.0f);
            if (prof != null) {
                lista.add(new SMBShadowCena.Projetor(SMBShadowCena.RELEVO, x, y, z, mapaCor, prof,
                        SMBShadowPoste.parte(sp.getName())));
            }
        }
    }

    private static SMBShadowCena montarCena() {
        ArrayList<SMBShadowCena.Nivel> lista = new ArrayList<>();
        int zMin = Integer.MAX_VALUE;
        int zMax = Integer.MIN_VALUE;
        for (Entrada e : NECESSARIAS) {
            if (e.niveis == null) {
                continue;
            }
            for (SMBShadowCena.Nivel nivel : e.niveis) {
                if (nivel == null || (nivel.existe() == 0L && nivel.projetores().length == 0 && nivel.arvores().length == 0)) {
                    continue;
                }
                lista.add(nivel);
                zMin = Math.min(zMin, nivel.z());
                zMax = Math.max(zMax, nivel.z());
            }
        }
        if (lista.isEmpty()) {
            zMin = 0;
            zMax = 0;
        }
        return new SMBShadowCena(versao, lista.toArray(new SMBShadowCena.Nivel[0]), zMin, zMax);
    }

    private static void podar() {
        java.util.HashSet<Entrada> manter = new java.util.HashSet<>(NECESSARIAS);
        Iterator<Map.Entry<Long, Entrada>> it = CACHE.entrySet().iterator();
        while (it.hasNext()) {
            Entrada e = it.next().getValue();
            if (!manter.contains(e)) {
                it.remove();
            }
        }
    }

    static String semSombra(String prefixos) {
        String[] lista = prefixos == null || prefixos.isBlank() ? new String[0] : prefixos.split(",");
        java.util.TreeMap<String, Integer> familias = new java.util.TreeMap<>();
        int vistos = 0;
        int semForma = 0;
        for (IsoSprite sp : zombie.iso.sprite.IsoSpriteManager.instance.namedMap.values()) {
            String nome = sp == null ? null : sp.getName();
            PropertyContainer p = sp == null ? null : sp.getProperties();
            if (nome == null || p == null || (lista.length > 0 && !comeca(nome, lista))) {
                continue;
            }
            vistos++;
            boolean vegetal = sp.isBush || p.has(IsoFlagType.vegitation) || p.has(IsoFlagType.canBeRemoved) || vegetacao(sp)
                    || (sp.attachedFloor && !cerca(sp, p));
            boolean piso = p.has(IsoFlagType.solidfloor) || p.has(IsoFlagType.FloorOverlay) || sp.renderLayer == 1;
            boolean plano = sp.cutN || sp.cutW || p.has(IsoFlagType.windowN) || p.has(IsoFlagType.windowW) || p.has(IsoFlagType.doorN)
                    || p.has(IsoFlagType.doorW) || (cerca(sp, p) && (p.has(IsoFlagType.HoppableN) || p.has(IsoFlagType.HoppableW)
                    || p.has(IsoFlagType.TallHoppableN) || p.has(IsoFlagType.TallHoppableW)));
            boolean relevo = sp.depthTexture != null && !sp.depthTexture.isEmpty();
            if (vegetal || piso || plano || relevo) {
                continue;
            }
            semForma++;
            int corte = nome.lastIndexOf('_');
            String familia = corte > 0 ? nome.substring(0, corte) : nome;
            familias.merge(familia, 1, Integer::sum);
        }
        StringBuilder s = new StringBuilder(4096);
        s.append("vistos=").append(vistos).append(";semForma=").append(semForma).append(";familias=").append(familias.size());
        for (java.util.Map.Entry<String, Integer> e : familias.entrySet()) {
            s.append(';').append(e.getKey()).append('=').append(e.getValue());
        }
        return s.toString();
    }

    static String objetoEm(int x, int y, int z) {
        int wx = Math.floorDiv(x, 8);
        int wy = Math.floorDiv(y, 8);
        Entrada e = CACHE.get(chave(wx, wy));
        if (e == null) {
            return "estado=fora_do_cache;versaoCena=" + cena.versao;
        }
        if (e.niveis == null) {
            return "estado=chunk_pendente;versaoCena=" + cena.versao;
        }
        int i = z - e.nivelMin;
        if (i < 0 || i >= e.niveis.length) {
            return "estado=nivel_fora;versaoCena=" + cena.versao;
        }
        SMBShadowCena.Nivel n = e.niveis[i];
        if (n == null) {
            return "estado=nivel_pendente;versaoCena=" + cena.versao;
        }
        int[] tipos = new int[10];
        for (SMBShadowCena.Projetor p : n.projetores()) {
            if (p.x() == x && p.y() == y && p.tipo() >= 0 && p.tipo() < tipos.length) {
                tipos[p.tipo()]++;
            }
        }
        int[] vegetais = new int[4];
        for (SMBShadowCena.Arvore a : n.arvores()) {
            if (a.x() == x && a.y() == y && a.tipo() >= 0 && a.tipo() < vegetais.length) {
                vegetais[a.tipo()]++;
            }
        }
        long bit = 1L << ((y - wy * 8) * 8 + (x - wx * 8));
        boolean publicado = false;
        for (SMBShadowCena.Nivel p : cena.niveis) {
            if (p == n) {
                publicado = true;
                break;
            }
        }
        return "estado=" + (e.sujo[i] ? "sujo" : "coletado") + ";publicado=" + publicado + ";versaoCena=" + cena.versao
                + ";existe=" + ((n.existe() & bit) != 0L) + ";exterior=" + ((n.exterior() & bit) != 0L)
                + ";parede_n=" + tipos[SMBShadowCena.PAREDE_N] + ";parede_w=" + tipos[SMBShadowCena.PAREDE_W]
                + ";piso=" + tipos[SMBShadowCena.PISO] + ";relevo=" + tipos[SMBShadowCena.RELEVO]
                + ";veu_n=" + tipos[SMBShadowCena.VEU_N] + ";veu_w=" + tipos[SMBShadowCena.VEU_W]
                + ";canteiro=" + tipos[SMBShadowCena.CANTEIRO] + ";cerca_n=" + tipos[SMBShadowCena.CERCA_N]
                + ";cerca_w=" + tipos[SMBShadowCena.CERCA_W] + ";arvore=" + vegetais[SMBShadowCena.ARVORE]
                + ";moita=" + vegetais[SMBShadowCena.MOITA] + ";capim=" + vegetais[SMBShadowCena.CAPIM]
                + ";horta=" + vegetais[SMBShadowCena.HORTA];
    }

    private static long chave(int wx, int wy) {
        return ((long) wx << 32) ^ (wy & 0xffffffffL);
    }
}
