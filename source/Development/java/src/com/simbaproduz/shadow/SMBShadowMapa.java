package com.simbaproduz.shadow;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

final class SMBShadowMapa {
    static final int PLANO_FLOATS = 14;
    private static final int RELEVO_FLOATS = 26;
    private static final long PONTOS_POR_ITEM = 120_000L;
    private static final long ORCAMENTO_PONTOS = 600_000L;
    private static final double TEXELS_POR_U_NO_ZOOM_1 = 48.0;
    private static final int GRADE_MAXIMA = 128 * 256;
    private boolean canteirosLotes = true;
    private int canteirosDentro;
    private int canteirosPequenos;
    private static final double PIXELS_MINIMOS = 4.0;
    private static final double PAREDE_W = 0.045;
    private static final double PAREDE_N = 0.06;
    private static final double EMENDA = 0.07;
    private static final double MARGEM = 0.15;
    private static final double ZOOM_FOLGA = 1.25;
    private static final int QUADROS_ENTRE_SOIS = 8;
    private static final int BIT_EXTERIOR = 1;
    private static final int BIT_PAREDE_N = 2;
    private static final int BIT_PAREDE_W = 4;
    private static final int BIT_OBJETO = 8;
    private static final int BIT_PLANTA = 16;
    private static final int BIT_CAIXA = 32;
    private static final int BIT_COBERTO = 64;
    private static final int BIT_COMODO = 16;
    private static final int BIT_VAO_W = 32;
    private static final int BIT_VAO_N = 64;
    private static final double QUINA = 0.03;
    private static final double PE_PAREDE = 0.03;
    private static final double PE_CELULA = 0.02;
    private int vaosMascara;
    private int dentroMascara;
    private boolean vaosNaMascara;

    private record Lote(int cor, int prof, int primeiro, int quantos, int gx, int gy, double estica) {
    }

    private final SMBShadowAlvo[] alvos = {new SMBShadowAlvo(), new SMBShadowAlvo()};
    private long geracaoEstatica;
    private int foraDaRegiao;
    private int semTextura;
    private int frente = -1;
    private int limiteRes;

    private boolean trabalhando;
    private int proximoItem;
    private int fatiasDoTrabalho;
    private SMBShadowCena cenaDoTrabalho;
    private int jogadorDoTrabalho;
    private List<SMBShadowCena.Projetor> ultimosPlanos;
    private List<SMBShadowCena.Projetor> ultimosRelevos;
    private Set<SMBShadowPoste.Posicao> ultimasBasesPostes = Set.of();
    private double ultimoEspaco = -1;
    private double ultimoOx = Double.NaN;
    private double ultimoOy = Double.NaN;
    private long lotesReaproveitados;
    private long quadro;
    private long quadroDaTroca = Long.MIN_VALUE / 2;
    private SMBShadowCena cenaMascara;
    private long versaoMascara = Long.MIN_VALUE;
    private boolean canteirosMascara;
    private long mascarasReaproveitadas;

    private long versaoLotes = Long.MIN_VALUE;
    private double loteOx;
    private double loteOy;
    private int vboPlanos;
    private int vboRelevo;
    private int vboGrade;
    private long bytesPlanos;
    private long bytesRelevo;
    private final List<Lote> lotesPlanos = new ArrayList<>();
    private final List<Lote> lotesRelevo = new ArrayList<>();
    private int totalPlanos;
    private int totalRelevo;
    private long pontosRelevo;
    private long pontosDesenhados;
    private double wuLotes;
    private SMBShadowProgramas.Programa progPlano;
    private SMBShadowProgramas.Programa progRelevo;

    private int texMascara;
    private int mascaraM;
    private int mascaraNiveis;
    private int mascaraX0;
    private int mascaraY0;
    private int mascaraZ0;
    private ByteBuffer mascaraDados;
    private int texDentro;
    private ByteBuffer dentroDados;
    private long bytesDentro;

    private final double[] regiao = new double[4];

    boolean pronto() {
        return frente >= 0;
    }

    SMBShadowAlvo frente() {
        return frente < 0 ? null : alvos[frente];
    }

    int textura() {
        return alvos[frente].textura;
    }

    int veuFrente() {
        return alvos[frente].veu;
    }

    int larguraFrente() {
        return alvos[frente].largura;
    }

    int alturaFrente() {
        return alvos[frente].altura;
    }

    int mascara() {
        return texMascara;
    }

    int dentro() {
        return texDentro;
    }

    double u0Relativo(SMBShadowRetrato r) {
        return alvos[frente].u0 - (r.origemX() - r.origemY());
    }

    double v0Relativo(SMBShadowRetrato r) {
        return alvos[frente].v0 - (r.origemX() + r.origemY());
    }

    double wu() {
        return alvos[frente].wu;
    }

    double wv() {
        return alvos[frente].wv;
    }

    double zMax() {
        return alvos[frente].zMax;
    }

    double zMin() {
        return alvos[frente].zMin;
    }

    double sombraLeste() {
        return alvos[frente].sx;
    }

    double sombraSul() {
        return alvos[frente].sy;
    }

    int mascaraM() {
        return mascaraM;
    }

    int vaosMascara() {
        return vaosMascara;
    }

    int dentroMascara() {
        return dentroMascara;
    }

    int mascaraNiveis() {
        return mascaraNiveis;
    }

    double mascaraX0Relativo(SMBShadowRetrato r) {
        return mascaraX0 - r.origemX();
    }

    double mascaraY0Relativo(SMBShadowRetrato r) {
        return mascaraY0 - r.origemY();
    }

    int mascaraZ0() {
        return mascaraZ0;
    }

    double raioPontoTexels() {
        if (frente < 0) {
            return 2.0;
        }
        return tamanhoPonto(alvos[frente].wu) * 0.5;
    }

    long vram() {
        long mapa = alvos[0].bytes() + alvos[1].bytes();
        long mascara = (long) mascaraM * mascaraM * mascaraNiveis + bytesDentro;
        long grade = vboGrade == 0 ? 0L : GRADE_MAXIMA * 8L;
        return mapa + mascara + grade + bytesPlanos + bytesRelevo;
    }

    void preparar(SMBShadowRetrato r, SMBShadowProgramas programas, SMBShadowTempoGPU tempo) {
        SMBShadowCena cena = r.cena;
        if (cena == null) {
            return;
        }
        int zLo = Math.max(r.nivelMin, cena.nivelMin);
        int zHi = Math.max(zLo, Math.min(r.nivelMax, cena.nivelMax)) + 1;
        regiaoVisivel(r, zLo, zHi);
        quadro++;
        boolean estavel = SMBShadowEstado.solEstavel();
        boolean frenteServe = frente >= 0 && (serve(alvos[frente], r, cena, zLo, zHi)
                || (estavel && !trabalhando && quadro - quadroDaTroca < QUADROS_ENTRE_SOIS && serveSemSol(alvos[frente], r, cena, zLo, zHi)));
        if (frenteServe) {
            trabalhando = false;
            if (vaosNaMascara != (SMBShadowEstado.solJanela() || SMBShadowEstado.luarJanela())) {
                SMBShadowAlvo f = alvos[frente];
                montarMascara(r, cena, f.zLo, f.zHi);
            }
            return;
        }
        int fundo = frente < 0 ? 0 : 1 - frente;
        SMBShadowAlvo alvo = alvos[fundo];
        if (!trabalhando || jogadorDoTrabalho != r.jogador || !segue(alvo, zLo, zHi) || !(estavel || mesmaLuz(alvo, r))) {
            int[] tam = tamanhoDesejado(r);
            if (alvo.fbo == 0 || alvo.largura != tam[0] || alvo.altura != tam[1] || limiteRes != r.resolucao) {
                limiteRes = r.resolucao;
                alvo.criar(tam[0], tam[1], true);
            }
            iniciar(alvo, r, cena, zLo, zHi);
        }
        if (cenaDoTrabalho.versao != versaoLotes || canteirosLotes != SMBShadowEstado.canteiros()
                || Math.abs(r.origemX() - loteOx) > 512 || Math.abs(r.origemY() - loteOy) > 512) {
            montarLotes(cenaDoTrabalho, r);
            proximoItem = 0;
            fatiasDoTrabalho = 0;
            pontosDesenhados = 0;
            alvo.limpar();
        }
        if (programas != null) {
            if (progPlano == null) {
                progPlano = programas.obter(SMBShadowProgramas.PLANO, SMBShadowProgramas.PLANO);
                progRelevo = programas.obter(SMBShadowProgramas.RELEVO, SMBShadowProgramas.RELEVO);
            }
        }
        if (tempo != null) {
            tempo.abrir(0);
        }
        boolean descoberto = frente < 0 || !dentroDe(alvos[frente]);
        boolean terminou = fatia(alvo, r, descoberto && SMBShadowEstado.solLiso() ? 3L : 1L);
        if (tempo != null) {
            tempo.fechar();
        }
        fatiasDoTrabalho++;
        if (terminou) {
            trabalhando = false;
            frente = fundo;
            quadroDaTroca = quadro;
            alvo.geracao = ++geracaoEstatica;
            montarMascara(r, cena, alvo.zLo, alvo.zHi);
            SMBShadowEstado.mapasDesenhados.incrementAndGet();
            if (SMBShadowMedidor.ligado()) {
                SMBShadowMedidor.estatico(lotesPlanos.size() + contarChamadasRelevo(), totalPlanos * 2L,
                        pontosRelevo, fatiasDoTrabalho, pontosDesenhados);
                SMBShadowEstado.mapaInfo(String.format(Locale.ROOT, "wu%.0f_wv%.0f_planos%d_relevo%d_canteiros%d_canteirosPequenos%d_fora%d_espaco%.2f_z%d..%d_fatias%d_lotesReaproveitados%d_mascarasReaproveitadas%d_semTextura%d",
                        alvo.wu, alvo.wv, totalPlanos, totalRelevo, canteirosDentro, canteirosPequenos, foraDaRegiao, espacoCelula(alvo.wu), alvo.zLo, alvo.zHi, fatiasDoTrabalho,
                        lotesReaproveitados, mascarasReaproveitadas, semTextura));
            }
        }
    }

    private static int instanciasPorItem(Lote l) {
        long pontos = Math.max(1L, (long) l.gx() * l.gy());
        return (int) Math.max(1L, PONTOS_POR_ITEM / pontos);
    }

    private int contarChamadasRelevo() {
        int n = 0;
        for (Lote l : lotesRelevo) {
            int porItem = instanciasPorItem(l);
            n += (l.quantos() + porItem - 1) / porItem;
        }
        return n;
    }

    private boolean serve(SMBShadowAlvo a, SMBShadowRetrato r, SMBShadowCena cena, int zLo, int zHi) {
        return mesmaLuz(a, r) && serveSemSol(a, r, cena, zLo, zHi);
    }

    private static boolean mesmaLuz(SMBShadowAlvo a, SMBShadowRetrato r) {
        return a.sx == r.sombraLeste && a.sy == r.sombraSul;
    }

    private boolean cobreCena(SMBShadowAlvo a, SMBShadowCena cena, int zLo, int zHi) {
        return a.versao == cena.versao && a.canteiros == SMBShadowEstado.canteiros() && a.zLo == zLo && a.zHi == zHi
                && regiao[0] >= a.u0 && regiao[1] >= a.v0 && regiao[2] <= a.u0 + a.wu && regiao[3] <= a.v0 + a.wv;
    }

    private boolean segue(SMBShadowAlvo a, int zLo, int zHi) {
        return a.canteiros == SMBShadowEstado.canteiros() && a.zLo == zLo && a.zHi == zHi
                && regiao[2] - regiao[0] <= a.wu && regiao[3] - regiao[1] <= a.wv
                && regiao[0] < a.u0 + a.wu && regiao[1] < a.v0 + a.wv && regiao[2] > a.u0 && regiao[3] > a.v0;
    }

    private boolean serveSemSol(SMBShadowAlvo a, SMBShadowRetrato r, SMBShadowCena cena, int zLo, int zHi) {
        return cobreCena(a, cena, zLo, zHi) && !(SMBShadowEstado.solEstavel() && grossoDemais(a, r));
    }

    private boolean grossoDemais(SMBShadowAlvo a, SMBShadowRetrato r) {
        return grossoDemais(a.wu, a.largura, a.wv, a.altura, regiao[2] - regiao[0], regiao[3] - regiao[1], r.zoom, r.resolucao);
    }

    static boolean grossoDemais(double wuMapa, int larguraMapa, double wvMapa, int alturaMapa, double larguraRegiao, double alturaRegiao,
            double zoom, int resolucao) {
        if (larguraMapa <= 0 || alturaMapa <= 0) {
            return false;
        }
        double wu = larguraComMargem(larguraRegiao);
        double wv = larguraComMargem(alturaRegiao);
        int[] tam = tamanhoPara(wu, wv, zoom, resolucao);
        return wuMapa / larguraMapa > ZOOM_FOLGA * (wu / tam[0]) || wvMapa / alturaMapa > ZOOM_FOLGA * (wv / tam[1]);
    }

    static double larguraComMargem(double largura) {
        return Math.ceil((largura + 2.0 * (largura * MARGEM + 1.0)) / 4.0) * 4.0;
    }

    static int[] tamanhoPara(double wu, double wv, double zoom, int resolucao) {
        double densidade = TEXELS_POR_U_NO_ZOOM_1 / Math.max(0.1, zoom);
        int teto = Math.max(1024, resolucao);
        int lu = (int) Math.min(teto, Math.max(512, Math.ceil(wu * densidade / 512.0) * 512));
        int lv = (int) Math.min(teto, Math.max(512, Math.ceil(wv * densidade / 512.0) * 512));
        return new int[] {lu, lv};
    }

    private void iniciar(SMBShadowAlvo a, SMBShadowRetrato r, SMBShadowCena cena, int zLo, int zHi) {
        double margemU = (regiao[2] - regiao[0]) * MARGEM + 1.0;
        double margemV = (regiao[3] - regiao[1]) * MARGEM + 1.0;
        a.wu = Math.ceil((regiao[2] - regiao[0] + 2.0 * margemU) / 4.0) * 4.0;
        a.wv = Math.ceil((regiao[3] - regiao[1] + 2.0 * margemV) / 4.0) * 4.0;
        a.u0 = SMBShadowConta.encaixar(regiao[0] - margemU, a.wu / a.largura);
        a.v0 = SMBShadowConta.encaixar(regiao[1] - margemV, a.wv / a.altura);
        a.zLo = zLo;
        a.zHi = zHi;
        a.canteiros = SMBShadowEstado.canteiros();
        a.zMin = zLo;
        a.zMax = zHi + 7;
        a.sx = r.sombraLeste;
        a.sy = r.sombraSul;
        a.versao = cena.versao;
        trabalhando = true;
        proximoItem = 0;
        fatiasDoTrabalho = 0;
        pontosDesenhados = 0;
        cenaDoTrabalho = cena;
        jogadorDoTrabalho = r.jogador;
        versaoLotes = Long.MIN_VALUE;
        a.limpar();
    }

    private void regiaoVisivel(SMBShadowRetrato r, int zLo, int zHi) {
        double zr = Math.max(r.zoom, r.zoomRegiao);
        double ox = r.offX + r.telaLargura * (r.zoom - zr) * 0.5;
        double oy = r.offY + r.telaAltura * (r.zoom - zr) * 0.5;
        double d1a = ox / 64.0;
        double d1b = (r.telaLargura * zr + ox) / 64.0;
        double d2a = oy / 32.0;
        double d2b = (r.telaAltura * zr + oy) / 32.0;
        double su = r.sombraLeste - r.sombraSul;
        double sv = 6.0 + r.sombraLeste + r.sombraSul;
        regiao[0] = Math.min(d1a + zLo * su, d1a + zHi * su) - 1.0;
        regiao[1] = Math.min(d2a + zLo * sv, d2a + zHi * sv) - 1.0;
        regiao[2] = Math.max(d1b + zLo * su, d1b + zHi * su) + 1.0;
        regiao[3] = Math.max(d2b + zLo * sv, d2b + zHi * sv) + 1.0;
    }

    private int[] tamanhoDesejado(SMBShadowRetrato r) {
        return tamanhoPara(larguraComMargem(regiao[2] - regiao[0]), larguraComMargem(regiao[3] - regiao[1]), r.zoom, r.resolucao);
    }

    private void montarLotes(SMBShadowCena cena, SMBShadowRetrato r) {
        loteOx = r.origemX();
        loteOy = r.origemY();
        wuLotes = alvos[frente < 0 ? 0 : 1 - frente].wu;
        double minimoCelula = PIXELS_MINIMOS * r.zoom;
        double sombraPorAltura = Math.max(0.35, Math.hypot(r.sombraLeste, r.sombraSul) / SMBShadowConta.ANDAR);
        canteirosLotes = SMBShadowEstado.canteiros();
        canteirosDentro = 0;
        canteirosPequenos = 0;
        List<SMBShadowCena.Projetor> planos = new ArrayList<>();
        List<SMBShadowCena.Projetor> relevos = new ArrayList<>();
        Set<SMBShadowPoste.Posicao> basesPostes = new HashSet<>();
        SMBShadowAlvo regiaoAlvo = alvos[frente < 0 ? 0 : 1 - frente];
        int fora = 0;
        int texturaZero = 0;
        for (SMBShadowCena.Nivel nivel : cena.niveis) {
            for (SMBShadowCena.Projetor p : nivel.projetores()) {
                if (p.poste() != null && p.poste().base) {
                    basesPostes.add(new SMBShadowPoste.Posicao(p.x(), p.y(), p.z(), p.poste().familia));
                }
                if (p.cor().textura().getID() == 0) {
                    texturaZero++;
                    continue;
                }
                if (!alcanca(p, regiaoAlvo)) {
                    fora++;
                    continue;
                }
                if (p.tipo() == SMBShadowCena.CANTEIRO) {
                    if (!canteirosLotes) {
                        continue;
                    }
                    if (p.prof().textura().getID() != 0 && p.cor().altura() * sombraPorAltura >= minimoCelula) {
                        relevos.add(p);
                        canteirosDentro++;
                    } else {
                        canteirosPequenos++;
                    }
                } else if (p.tipo() == SMBShadowCena.RELEVO) {
                    if (p.prof().textura().getID() != 0
                            && p.cor().altura() * sombraPorAltura >= minimoCelula) {
                        relevos.add(p);
                    }
                } else {
                    planos.add(p);
                }
            }
        }
        semTextura = texturaZero;
        double espacoAgora = espacoCelula(wuLotes);
        if (SMBShadowEstado.solEstavel() && vboPlanos != 0 && vboRelevo != 0 && espacoAgora == ultimoEspaco && loteOx == ultimoOx && loteOy == ultimoOy
                && planos.equals(ultimosPlanos) && relevos.equals(ultimosRelevos)
                && basesPostes.equals(ultimasBasesPostes)) {
            lotesReaproveitados++;
            versaoLotes = cena.versao;
            foraDaRegiao = fora;
            return;
        }
        ultimosPlanos = new ArrayList<>(planos);
        ultimosRelevos = new ArrayList<>(relevos);
        ultimasBasesPostes = basesPostes;
        ultimoEspaco = espacoAgora;
        ultimoOx = loteOx;
        ultimoOy = loteOy;
        planos.sort(Comparator.comparingInt(SMBShadowMapa::modoPlano).thenComparingInt(p -> p.cor().textura().getID()));
        relevos.sort(Comparator.comparingLong(p -> ((long) p.cor().textura().getID() << 32) | p.prof().textura().getID()));
        lotesPlanos.clear();
        lotesRelevo.clear();
        FloatBuffer fp = MemoryUtil.memAllocFloat(Math.max(1, planos.size() * 6 * PLANO_FLOATS));
        try {
            int vertices = 0;
            int corAtual = -1;
            int veuAtual = -1;
            int inicio = 0;
            for (SMBShadowCena.Projetor p : planos) {
                int cor = p.cor().textura().getID();
                int ehVeu = modoPlano(p);
                if (cor != corAtual || ehVeu != veuAtual) {
                    if (vertices > inicio) {
                        lotesPlanos.add(new Lote(corAtual, veuAtual, inicio, vertices - inicio, 0, 0, 1.0));
                    }
                    corAtual = cor;
                    veuAtual = ehVeu;
                    inicio = vertices;
                }
                vertices += quad(fp, p);
            }
            if (vertices > inicio) {
                lotesPlanos.add(new Lote(corAtual, veuAtual, inicio, vertices - inicio, 0, 0, 1.0));
            }
            totalPlanos = vertices / 6;
            fp.flip();
            if (vboPlanos == 0) {
                vboPlanos = GL15.glGenBuffers();
            }
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboPlanos);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fp, GL15.GL_STATIC_DRAW);
            bytesPlanos = (long) fp.remaining() * 4L;
        } finally {
            MemoryUtil.memFree(fp);
        }
        double espaco = espacoCelula(wuLotes);
        List<SMBShadowCena.Projetor> validos = new ArrayList<>(relevos.size());
        List<long[]> chaves = new ArrayList<>(relevos.size());
        Set<SMBShadowPoste.Posicao> toposPostes = new HashSet<>();
        for (SMBShadowCena.Projetor p : relevos) {
            SMBShadowCena.Mapa c = p.cor();
            SMBShadowCena.Mapa d = p.prof();
            float rx0 = Math.max(c.ox(), d.ox());
            float ry0 = Math.max(c.oy(), d.oy());
            float rx1 = Math.min(c.ox() + c.largura(), d.ox() + d.largura());
            float ry1 = Math.min(c.oy() + c.altura(), d.oy() + d.altura());
            if (rx1 <= rx0 || ry1 <= ry0) {
                continue;
            }
            int gx = potencia((rx1 - rx0) / espaco, 4, 128);
            long esticado = (long) SMBShadowPoste.haste(p.poste(), p.x(), p.y(), p.z(), basesPostes).classe() << 40;
            int gy = potencia((ry1 - ry0) / espaco, 4, 256);
            validos.add(p);
            if (p.poste() != null && !p.poste().base) {
                toposPostes.add(new SMBShadowPoste.Posicao(p.x(), p.y(), p.z(), p.poste().familia));
            }
            chaves.add(new long[] {((long) c.textura().getID() << 32) | d.textura().getID(), esticado | ((long) gx << 16) | gy, validos.size() - 1});
        }
        chaves.sort((a, b) -> a[0] != b[0] ? Long.compare(a[0], b[0]) : Long.compare(a[1], b[1]));
        FloatBuffer fr = MemoryUtil.memAllocFloat(Math.max(1, validos.size() * RELEVO_FLOATS));
        long pontos = 0;
        try {
            int n = 0;
            long chaveAtual = Long.MIN_VALUE;
            long classeAtual = Long.MIN_VALUE;
            int inicio = 0;
            int corAtual = 0;
            int profAtual = 0;
            double esticaAtual = 1.0;
            for (long[] k : chaves) {
                SMBShadowCena.Projetor p = validos.get((int) k[2]);
                SMBShadowCena.Mapa c = p.cor();
                SMBShadowCena.Mapa d = p.prof();
                SMBShadowPoste.Haste haste = SMBShadowPoste.haste(p.poste(), p.x(), p.y(), p.z(), basesPostes);
                if (k[0] != chaveAtual || k[1] != classeAtual) {
                    if (n > inicio) {
                        lotesRelevo.add(new Lote(corAtual, profAtual, inicio, n - inicio, (int) ((classeAtual >> 16) & 0xffff), (int) (classeAtual & 0xffff), esticaAtual));
                    }
                    chaveAtual = k[0];
                    classeAtual = k[1];
                    corAtual = c.textura().getID();
                    profAtual = d.textura().getID();
                    esticaAtual = SMBShadowPoste.esticamento(haste);
                    inicio = n;
                }
                float rx0 = Math.max(c.ox(), d.ox());
                float ry0 = Math.max(c.oy(), d.oy());
                float rx1 = Math.min(c.ox() + c.largura(), d.ox() + d.largura());
                float ry1 = Math.min(c.oy() + c.altura(), d.oy() + d.altura());
                SMBShadowPoste.Deslocamento ajuste = SMBShadowPoste.ajustar(p.poste(), p.x(), p.y(), p.z(), basesPostes);
                fr.put((float) (p.x() - loteOx) + ajuste.x()).put((float) (p.y() - loteOy) + ajuste.y()).put(p.z());
                fr.put(rx0).put(ry0).put(rx1).put(ry1);
                fr.put(c.ox()).put(c.oy()).put(c.u0()).put(c.v0()).put(c.du()).put(c.dv());
                fr.put(d.ox()).put(d.oy()).put(d.u0()).put(d.v0()).put(d.du()).put(d.dv());
                fr.put(p.tipo() == SMBShadowCena.CANTEIRO ? 1.0f : (float) idQuadrado(p.x(), p.y()));
                fr.put(SMBShadowPoste.primeiraLinhaBase(p.poste(), p.x(), p.y(), p.z(), toposPostes));
                fr.put(ajuste.prolongamentoHaste());
                fr.put((float) haste.ganho()).put((float) haste.inicio()).put((float) haste.faixa()).put((float) haste.limite());
                pontos += ((k[1] >> 16) & 0xffff) * (k[1] & 0xffff);
                n++;
            }
            if (n > inicio) {
                lotesRelevo.add(new Lote(corAtual, profAtual, inicio, n - inicio, (int) ((classeAtual >> 16) & 0xffff), (int) (classeAtual & 0xffff), esticaAtual));
            }
            totalRelevo = n;
            pontosRelevo = pontos;
            fr.flip();
            if (vboRelevo == 0) {
                vboRelevo = GL15.glGenBuffers();
            }
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboRelevo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fr, GL15.GL_STATIC_DRAW);
            bytesRelevo = (long) fr.remaining() * 4L;
        } finally {
            MemoryUtil.memFree(fr);
        }
        versaoLotes = cena.versao;
        foraDaRegiao = fora;
    }

    private static boolean alcanca(SMBShadowCena.Projetor p, SMBShadowAlvo a) {
        if (a.wu <= 0 || a.wv <= 0) {
            return true;
        }
        double h = switch (p.tipo()) {
            case SMBShadowCena.PISO -> 0.0;
            case SMBShadowCena.RELEVO, SMBShadowCena.CANTEIRO -> Math.max(0.2, (224.0 - p.cor().oy()) / 192.0 + 0.1);
            default -> 1.0;
        };
        double su = a.sx - a.sy;
        double sv = a.sx + a.sy;
        double z0 = p.z();
        double z1 = p.z() + h;
        double du = p.x() - p.y();
        double dv = p.x() + p.y();
        double uMin = du - 1.0 + Math.min(z0 * su, z1 * su);
        double uMax = du + 1.0 + Math.max(z0 * su, z1 * su);
        double vMin = dv + Math.min(z0 * sv, z1 * sv);
        double vMax = dv + 2.0 + Math.max(z0 * sv, z1 * sv);
        return uMax >= a.u0 && uMin <= a.u0 + a.wu && vMax >= a.v0 && vMin <= a.v0 + a.wv;
    }

    private static int modoPlano(SMBShadowCena.Projetor p) {
        boolean veu = p.tipo() == SMBShadowCena.VEU_N || p.tipo() == SMBShadowCena.VEU_W;
        return (p.cerca() ? 2 : 0) + (veu ? 1 : 0);
    }

    private int quad(FloatBuffer fb, SMBShadowCena.Projetor p) {
        return escreverPlano(fb, p, loteOx, loteOy);
    }

    static boolean planoW(int tipo) {
        return tipo == SMBShadowCena.PAREDE_W || tipo == SMBShadowCena.VEU_W || tipo == SMBShadowCena.CERCA_W;
    }

    static boolean planoN(int tipo) {
        return tipo == SMBShadowCena.PAREDE_N || tipo == SMBShadowCena.VEU_N || tipo == SMBShadowCena.CERCA_N;
    }

    static int escreverPlano(FloatBuffer fb, SMBShadowCena.Projetor p, double ox, double oy) {
        int x = p.x();
        int y = p.y();
        int z = p.z();
        double ax;
        double ay;
        double bx;
        double by;
        double z0;
        double z1;
        boolean plano = p.tipo() == SMBShadowCena.PISO;
        boolean nova = SMBShadowEstado.paradaNova();
        double pe = nova ? PE_PAREDE : 0.0;
        double emendaPiso = nova ? EMENDA : 0.0;
        if (planoW(p.tipo())) {
            ax = x + PAREDE_W;
            ay = y - EMENDA;
            bx = x + PAREDE_W;
            by = y + 1.0 + EMENDA;
            z0 = z - pe;
            z1 = z + 1.0;
        } else if (planoN(p.tipo())) {
            ax = x - EMENDA;
            ay = y + PAREDE_N;
            bx = x + 1.0 + EMENDA;
            by = y + PAREDE_N;
            z0 = z - pe;
            z1 = z + 1.0;
        } else {
            ax = x - emendaPiso;
            ay = y - emendaPiso;
            bx = x + 1.0 + emendaPiso;
            by = y + 1.0 + emendaPiso;
            z0 = z;
            z1 = z;
        }
        for (int k = 0; k < 6; k++) {
            int c = k == 0 || k == 3 ? 0 : k == 1 ? 1 : k == 2 || k == 4 ? 2 : 3;
            double wx;
            double wy;
            double wz;
            if (plano) {
                wx = c == 0 || c == 3 ? ax : bx;
                wy = c == 0 || c == 1 ? ay : by;
                wz = z0;
            } else {
                wx = c == 0 || c == 3 ? ax : bx;
                wy = c == 0 || c == 3 ? ay : by;
                wz = c <= 1 ? z0 : z1;
            }
            fb.put((float) (wx - ox)).put((float) (wy - oy)).put((float) wz);
            boolean prende = !plano || nova;
            double cx = prende ? Math.max(x + QUINA, Math.min(x + 1.0 - QUINA, wx)) : wx;
            double cy = prende ? Math.max(y + QUINA, Math.min(y + 1.0 - QUINA, wy)) : wy;
            double cz = !plano && nova ? Math.max(wz, z + PE_CELULA) : wz;
            fb.put((float) SMBShadowConta.celulaX(cx, cy, x, y));
            fb.put((float) SMBShadowConta.celulaY(cx, cy, cz, x, y, z));
            SMBShadowCena.Mapa m = p.cor();
            fb.put(m.ox()).put(m.oy()).put(m.largura()).put(m.altura());
            fb.put(m.u0()).put(m.v0()).put(m.du()).put(m.dv());
            fb.put((float) idQuadrado(x, y));
        }
        return 6;
    }

    static int bitMascara(int tipo, boolean canteiros) {
        return switch (tipo) {
            case SMBShadowCena.PAREDE_N, SMBShadowCena.VEU_N, SMBShadowCena.CERCA_N -> BIT_PAREDE_N;
            case SMBShadowCena.PAREDE_W, SMBShadowCena.VEU_W, SMBShadowCena.CERCA_W -> BIT_PAREDE_W;
            case SMBShadowCena.RELEVO -> BIT_OBJETO | BIT_CAIXA;
            case SMBShadowCena.CANTEIRO -> canteiros ? BIT_OBJETO | BIT_PLANTA : 0;
            default -> 0;
        };
    }

    static double idQuadrado(int x, int y) {
        return ((((x & 127) << 7) | (y & 127)) + 1) / 65535.0;
    }

    private double pxPorTexel(double wu) {
        SMBShadowAlvo a = alvos[frente < 0 ? 0 : 1 - frente];
        int largura = a.largura > 0 ? a.largura : 2048;
        return 64.0 * wu / largura;
    }

    private double espacoCelula(double wu) {
        return Math.max(2.0, 1.25 * pxPorTexel(wu));
    }

    private double tamanhoPonto(double wu) {
        double espacoTexels = espacoCelula(wu) / pxPorTexel(wu);
        return Math.max(2.0, Math.ceil(espacoTexels + 0.75));
    }

    static int linhasDoSol(int gx, int gy, double espaco, double texelU, double texelV, double ponto, double sx, double sy, double estica) {
        double passo = espaco * estica / 192.0 * Math.max(Math.abs(sx - sy) / texelU, Math.abs(sx + sy) / texelV) / ponto;
        int k = 1;
        while (k < passo && gy * k < 512 && (long) gx * gy * k * 2L <= GRADE_MAXIMA) {
            k <<= 1;
        }
        return gy * k;
    }

    private static int potencia(double valor, int minimo, int maximo) {
        int n = minimo;
        while (n < valor && n < maximo) {
            n <<= 1;
        }
        return n;
    }

    private void grade() {
        if (vboGrade != 0) {
            return;
        }
        FloatBuffer f = MemoryUtil.memAllocFloat(GRADE_MAXIMA * 2);
        try {
            for (int i = 0; i < GRADE_MAXIMA * 2; i++) {
                f.put(0f);
            }
            f.flip();
            vboGrade = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboGrade);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, f, GL15.GL_STATIC_DRAW);
        } finally {
            MemoryUtil.memFree(f);
        }
    }

    void uniformesMapa(SMBShadowProgramas.Programa p, SMBShadowAlvo a, SMBShadowRetrato r) {
        GL20.glUniform2f(p.local("uDeslocLote"), (float) (loteOx - r.origemX()), (float) (loteOy - r.origemY()));
        GL20.glUniform2f(p.local("uSombra"), (float) a.sx, (float) a.sy);
        GL20.glUniform4f(p.local("uMapaGeo"), (float) (a.u0 - (r.origemX() - r.origemY())),
                (float) (a.v0 - (r.origemX() + r.origemY())), (float) (1.0 / a.wu), (float) (1.0 / a.wv));
        GL20.glUniform2f(p.local("uMapaZ"), (float) a.zMax, (float) (1.0 / (a.zMax - a.zMin)));
    }

    private void estadoDoMapa(SMBShadowAlvo a) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, a.fbo);
        GL11.glViewport(0, 0, a.largura, a.altura);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        a.desenharEmTudo();
        mascaras(false, true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
        for (int i = 0; i < SMBShadowGLState.ATRIBUTOS; i++) {
            GL20.glDisableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 0);
        }
    }

    private int planosPorItem(SMBShadowAlvo a) {
        double inclinacao = Math.hypot(a.sx, a.sy);
        return (int) Math.max(8, Math.min(200, 200.0 / (1.0 + inclinacao)));
    }

    private boolean dentroDe(SMBShadowAlvo a) {
        return regiao[0] >= a.u0 && regiao[1] >= a.v0 && regiao[2] <= a.u0 + a.wu && regiao[3] <= a.v0 + a.wv;
    }

    private boolean fatia(SMBShadowAlvo a, SMBShadowRetrato r, long multiplo) {
        estadoDoMapa(a);
        grade();
        long orcamento = ORCAMENTO_PONTOS * multiplo;
        int porItem = planosPorItem(a);
        int itensPlanos = (totalPlanos + porItem - 1) / porItem;
        long custoPlano = (long) (3000.0 * (1.0 + Math.hypot(a.sx, a.sy)));
        int total = itensPlanos + itensRelevo();
        while (proximoItem < total && orcamento > 0) {
            if (proximoItem < itensPlanos) {
                int primeiro = proximoItem * porItem;
                int ultimo = Math.min(totalPlanos, primeiro + porItem);
                desenharPlanos(a, r, primeiro, ultimo);
                orcamento -= (ultimo - primeiro) * custoPlano;
            } else {
                long feitos = desenharRelevo(a, r, proximoItem - itensPlanos);
                pontosDesenhados += feitos;
                orcamento -= feitos;
            }
            proximoItem++;
        }
        int erro = GL11.glGetError();
        if (erro != GL11.GL_NO_ERROR) {
            throw new IllegalStateException("mapa_gl_" + erro);
        }
        return proximoItem >= total;
    }

    private int itensRelevo() {
        return contarChamadasRelevo();
    }

    private void desenharPlanos(SMBShadowAlvo a, SMBShadowRetrato r, int planoInicial, int planoFinal) {
        if (lotesPlanos.isEmpty() || planoFinal <= planoInicial) {
            return;
        }
        int v0 = planoInicial * 6;
        int v1 = planoFinal * 6;
        SMBShadowProgramas.Programa p = progPlano;
        GL20.glUseProgram(p.id);
        uniformesMapa(p, a, r);
        GL20.glUniform1i(p.local("uCor"), 0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboPlanos);
        int passo = PLANO_FLOATS * 4;
        for (int i = 0; i < 5; i++) {
            GL20.glEnableVertexAttribArray(i);
        }
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, passo, 0L);
        GL20.glVertexAttribPointer(1, 2, GL11.GL_FLOAT, false, passo, 12L);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, passo, 20L);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_FLOAT, false, passo, 36L);
        GL20.glVertexAttribPointer(4, 1, GL11.GL_FLOAT, false, passo, 52L);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        for (Lote l : lotesPlanos) {
            int ini = Math.max(v0, l.primeiro());
            int fim = Math.min(v1, l.primeiro() + l.quantos());
            if (fim <= ini) {
                continue;
            }
            boolean ehVeu = (l.prof() & 1) != 0;
            GL20.glUniform1i(p.local("uVeu"), l.prof());
            GL20.glUniform1f(p.local("uDensidadeVeu"), (float) SMBShadowEstado.densidadeVeu());
            if (ehVeu) {
                GL11.glDepthMask(false);
                mascaras(true, false);
                GL11.glEnable(GL11.GL_BLEND);
                GL14.glBlendEquation(GL14.GL_MAX);
                GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            } else {
                GL11.glDepthMask(true);
                mascaras(false, true);
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, l.cor());
            GL11.glDrawArrays(GL11.GL_TRIANGLES, ini, fim - ini);
        }
        GL11.glDepthMask(true);
        mascaras(false, true);
        GL11.glDisable(GL11.GL_BLEND);
        GL14.glBlendEquation(GL14.GL_FUNC_ADD);
        for (int i = 0; i < 5; i++) {
            GL20.glDisableVertexAttribArray(i);
        }
    }

    static void mascaras(boolean veu, boolean id) {
        GL30.glColorMaski(0, veu, veu, false, false);
        GL30.glColorMaski(1, id, false, false, false);
    }

    private long desenharRelevo(SMBShadowAlvo a, SMBShadowRetrato r, int item) {
        int restante = item;
        Lote lote = null;
        int inicio = 0;
        for (Lote l : lotesRelevo) {
            int porItem = instanciasPorItem(l);
            int partes = (l.quantos() + porItem - 1) / porItem;
            if (restante < partes) {
                lote = l;
                inicio = restante * porItem;
                break;
            }
            restante -= partes;
        }
        if (lote == null) {
            return 0;
        }
        int porItem = instanciasPorItem(lote);
        int quantos = Math.min(porItem, lote.quantos() - inicio);
        float ponto = (float) (tamanhoPonto(a.wu) + (lote.gx() <= 8 ? 1.0 : 0.0));
        int linhas = linhasDoSol(lote.gx(), lote.gy(), espacoCelula(wuLotes), a.wu / Math.max(1, a.largura), a.wv / Math.max(1, a.altura), ponto, a.sx, a.sy,
                lote.estica());
        SMBShadowProgramas.Programa p = progRelevo;
        GL20.glUseProgram(p.id);
        uniformesMapa(p, a, r);
        GL20.glUniform1i(p.local("uCor"), 0);
        GL20.glUniform1i(p.local("uProf"), 1);
        GL20.glUniform1f(p.local("uPonto"), ponto);
        GL20.glUniform2i(p.local("uGrade"), lote.gx(), linhas);
        GL11.glEnable(GL32.GL_PROGRAM_POINT_SIZE);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboGrade);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vboRelevo);
        for (int i = 1; i <= 8; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL33.glVertexAttribDivisor(i, 1);
        }
        int passo = RELEVO_FLOATS * 4;
        long base = (long) (lote.primeiro() + inicio) * passo;
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, passo, base);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, passo, base + 12L);
        GL20.glVertexAttribPointer(3, 4, GL11.GL_FLOAT, false, passo, base + 28L);
        GL20.glVertexAttribPointer(4, 2, GL11.GL_FLOAT, false, passo, base + 44L);
        GL20.glVertexAttribPointer(5, 4, GL11.GL_FLOAT, false, passo, base + 52L);
        GL20.glVertexAttribPointer(6, 2, GL11.GL_FLOAT, false, passo, base + 68L);
        GL20.glVertexAttribPointer(7, 3, GL11.GL_FLOAT, false, passo, base + 76L);
        GL20.glVertexAttribPointer(8, 4, GL11.GL_FLOAT, false, passo, base + 88L);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, lote.prof());
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, lote.cor());
        GL31.glDrawArraysInstanced(GL11.GL_POINTS, 0, lote.gx() * linhas, quantos);
        for (int i = 0; i <= 8; i++) {
            GL33.glVertexAttribDivisor(i, 0);
            GL20.glDisableVertexAttribArray(i);
        }
        GL11.glDisable(GL32.GL_PROGRAM_POINT_SIZE);
        return (long) quantos * lote.gx() * linhas;
    }

    private void montarMascara(SMBShadowRetrato r, SMBShadowCena cena, int zLo, int zHi) {
        SMBShadowAlvo a = alvos[frente];
        double su = a.sx - a.sy;
        double sv = a.sx + a.sy;
        double x0 = Double.MAX_VALUE;
        double y0 = Double.MAX_VALUE;
        double x1 = -Double.MAX_VALUE;
        double y1 = -Double.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            double u = (i & 1) == 0 ? a.u0 : a.u0 + a.wu;
            double v = (i & 2) == 0 ? a.v0 : a.v0 + a.wv;
            double z = (i & 4) == 0 ? zLo : zHi;
            double d1 = u - z * su;
            double aa = v - z * sv;
            double x = (aa + d1) * 0.5;
            double y = (aa - d1) * 0.5;
            x0 = Math.min(x0, x);
            y0 = Math.min(y0, y);
            x1 = Math.max(x1, x);
            y1 = Math.max(y1, y);
        }
        int m = (int) Math.min(512, Math.ceil(Math.max(x1 - x0, y1 - y0)) + 2);
        int niveis = Math.min(16, zHi - zLo + 1);
        SMBShadowCena cAgora = cenaDoTrabalho == null ? cena : cenaDoTrabalho;
        boolean vaosAgora = SMBShadowEstado.solJanela() || SMBShadowEstado.luarJanela();
        if (SMBShadowEstado.solEstavel() && texMascara != 0 && !vaosAgora && !vaosNaMascara && cAgora == cenaMascara && cAgora.versao == versaoMascara && canteirosLotes == canteirosMascara
                && m == mascaraM && niveis == mascaraNiveis && zLo == mascaraZ0
                && (int) Math.floor(x0) - 1 == mascaraX0 && (int) Math.floor(y0) - 1 == mascaraY0) {
            mascarasReaproveitadas++;
            return;
        }
        cenaMascara = cAgora;
        versaoMascara = cAgora.versao;
        canteirosMascara = canteirosLotes;
        mascaraX0 = (int) Math.floor(x0) - 1;
        mascaraY0 = (int) Math.floor(y0) - 1;
        mascaraZ0 = zLo;
        int tamanho = m * m * niveis;
        if (mascaraDados == null || mascaraDados.capacity() < tamanho) {
            if (mascaraDados != null) {
                MemoryUtil.memFree(mascaraDados);
            }
            mascaraDados = MemoryUtil.memAlloc(tamanho);
        }
        ByteBuffer dados = mascaraDados;
        dados.clear();
        dados.limit(tamanho);
        MemoryUtil.memSet(dados, 0);
        SMBShadowCena c = cenaDoTrabalho == null ? cena : cenaDoTrabalho;
        boolean vaos = SMBShadowEstado.solJanela() || SMBShadowEstado.luarJanela();
        vaosNaMascara = vaos;
        ByteBuffer dentro = null;
        if (vaos) {
            SMBShadowAberturas.comecar(tamanho);
            if (dentroDados == null || dentroDados.capacity() < tamanho) {
                if (dentroDados != null) {
                    MemoryUtil.memFree(dentroDados);
                }
                dentroDados = MemoryUtil.memAlloc(tamanho);
            }
            dentro = dentroDados;
            dentro.clear();
            dentro.limit(tamanho);
            MemoryUtil.memSet(dentro, 0);
        }
        for (SMBShadowCena.Nivel nivel : c.niveis) {
            int k = nivel.z() - zLo;
            if (k < 0 || k >= niveis) {
                continue;
            }
            long ext = nivel.exterior();
            if (ext == 0L && !vaos) {
                continue;
            }
            long com = vaos ? nivel.comodo() : 0L;
            for (int b = 0; b < 64; b++) {
                long bit = 1L << b;
                if (((ext | com) & bit) == 0L) {
                    continue;
                }
                int sx = nivel.wx() * 8 + (b & 7) - mascaraX0;
                int sy = nivel.wy() * 8 + (b >> 3) - mascaraY0;
                if (sx < 0 || sy < 0 || sx >= m || sy >= m) {
                    continue;
                }
                int i = (k * m + sy) * m + sx;
                if ((ext & bit) != 0L) {
                    dados.put(i, (byte) ((nivel.coberto() & bit) != 0L ? BIT_EXTERIOR | BIT_COBERTO : BIT_EXTERIOR));
                } else if (dentro != null) {
                    dentro.put(i, (byte) BIT_COMODO);
                    SMBShadowAberturas.comodo(i);
                }
            }
            for (SMBShadowCena.Projetor p : nivel.projetores()) {
                int bit = bitMascara(p.tipo(), canteirosLotes);
                int sx = p.x() - mascaraX0;
                int sy = p.y() - mascaraY0;
                if (bit == 0 || sx < 0 || sy < 0 || sx >= m || sy >= m) {
                    continue;
                }
                int i = (k * m + sy) * m + sx;
                dados.put(i, (byte) ((dados.get(i) & 0xff) | bit));
            }
            if (canteirosLotes) {
                for (SMBShadowCena.Arvore planta : nivel.arvores()) {
                    int sx = planta.x() - mascaraX0;
                    int sy = planta.y() - mascaraY0;
                    if (planta.tipo() != SMBShadowCena.HORTA || sx < 0 || sy < 0 || sx >= m || sy >= m) {
                        continue;
                    }
                    int i = (k * m + sy) * m + sx;
                    dados.put(i, (byte) ((dados.get(i) & 0xff) | BIT_PLANTA));
                }
            }
        }
        vaosMascara = 0;
        dentroMascara = 0;
        if (vaos) {
            for (SMBShadowCena.Nivel nivel : c.niveis) {
                int k = nivel.z() - zLo;
                if (k >= 0 && k < niveis && nivel.aberturas().length > 0) {
                    SMBShadowAberturas.marcar(m, mascaraX0, mascaraY0, k, nivel.aberturas(), nivel.wx(), nivel.wy(), a.sx, a.sy);
                    for (int v : nivel.aberturas()) {
                        int sx = nivel.wx() * 8 + (v & 7) - mascaraX0;
                        int sy = nivel.wy() * 8 + ((v >> 3) & 7) - mascaraY0;
                        if (sx < 0 || sy < 0 || sx >= m || sy >= m) {
                            continue;
                        }
                        int i = (k * m + sy) * m + sx;
                        int lados = (v >> 6) & 3;
                        int borda = ((lados & SMBShadowAberturas.OESTE) != 0 ? BIT_VAO_W : 0) | ((lados & SMBShadowAberturas.NORTE) != 0 ? BIT_VAO_N : 0);
                        dentro.put(i, (byte) ((dentro.get(i) & 0xff) | borda));
                    }
                }
            }
            SMBShadowAberturas.gravar(dentro);
            vaosMascara = SMBShadowAberturas.vaos();
            dentroMascara = SMBShadowAberturas.tocados();
        }
        subirDentro(dentro, m, niveis, tamanho);
        dados.position(0);
        dados.limit(tamanho);
        if (texMascara == 0) {
            texMascara = GL11.glGenTextures();
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texMascara);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, m, m * niveis, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, dados);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        mascaraM = m;
        mascaraNiveis = niveis;
    }

    private void subirDentro(ByteBuffer dentro, int m, int niveis, int tamanho) {
        if (dentro == null) {
            if (texDentro != 0) {
                GL11.glDeleteTextures(texDentro);
                texDentro = 0;
            }
            bytesDentro = 0;
            return;
        }
        dentro.position(0);
        dentro.limit(tamanho);
        if (texDentro == 0) {
            texDentro = GL11.glGenTextures();
        }
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texDentro);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, m, m * niveis, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, dentro);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        bytesDentro = tamanho;
    }

    boolean temAlvos() {
        return alvos[0].fbo != 0 || alvos[1].fbo != 0;
    }

    void liberarAlvos() {
        for (SMBShadowAlvo a : alvos) {
            a.liberar();
        }
        frente = -1;
        trabalhando = false;
    }

    void liberar() {
        liberarAlvos();
        if (vboPlanos != 0) {
            GL15.glDeleteBuffers(vboPlanos);
            vboPlanos = 0;
        }
        if (vboRelevo != 0) {
            GL15.glDeleteBuffers(vboRelevo);
            vboRelevo = 0;
        }
        if (vboGrade != 0) {
            GL15.glDeleteBuffers(vboGrade);
            vboGrade = 0;
        }
        if (texMascara != 0) {
            GL11.glDeleteTextures(texMascara);
            texMascara = 0;
        }
        if (mascaraDados != null) {
            MemoryUtil.memFree(mascaraDados);
            mascaraDados = null;
        }
        if (texDentro != 0) {
            GL11.glDeleteTextures(texDentro);
            texDentro = 0;
        }
        if (dentroDados != null) {
            MemoryUtil.memFree(dentroDados);
            dentroDados = null;
        }
        bytesDentro = 0;
        versaoLotes = Long.MIN_VALUE;
        progPlano = null;
        progRelevo = null;
        mascaraM = 0;
        mascaraNiveis = 0;
        bytesPlanos = 0;
        bytesRelevo = 0;
    }
}
