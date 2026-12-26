package com.simbaproduz.shadow;

import java.util.concurrent.atomic.AtomicLong;

public final class SMBShadowEstado {
    public static final int MODO_SOMBRA = 0;
    public static final int MODO_GRADE = 1;
    public static final int MODO_PROFUNDIDADE = 2;
    public static final int MODO_MAPA = 3;
    public static final int MODO_MASCARA = 4;
    public static final int MODO_LUZES = 5;
    public static final int MODO_CAMINHO = 6;
    public static final int PONTO_AGUA = 0;
    public static final int PONTO_FIM = 1;

    private static final Object TRAVA = new Object();
    private static volatile boolean ligado;
    private static volatile boolean falhou;
    private static volatile String motivoFalha = "";
    private static volatile String tipoFalha = "";
    private static boolean falhaAvisada;
    private static volatile int geracao;
    private static volatile int modo = MODO_SOMBRA;
    private static volatile boolean medirPedido;
    private static volatile String medidas = "";
    private static volatile String ultimaRecusa = "";
    private static volatile String copia = "";
    private static volatile String shader = "";
    private static volatile String luz = "";
    private static volatile double intensidade = 0.45;
    private static volatile double intensidadeBaixa = 0.32;
    private static volatile double elevacaoAlta = 50.0;
    private static volatile double elevacaoBaixa = 14.0;
    private static volatile double penumbra = 0.15;
    private static volatile double pontaPerda = 0.0;
    private static volatile double densidadeVeu = 0.75;
    private static volatile boolean rasteiro = true;
    private static volatile double rasteiroCheio = 0.35;
    private static volatile double rasteiroEmPe = 0.7;
    private static volatile double rasteiroTeto = 0.9;
    private static volatile double finoDe = 0.12;
    private static volatile double finoAte = 0.40;
    private static volatile double pontaPerto = 2.5;
    private static volatile double pontaLonge = 14.0;
    private static volatile int resolucaoMapa = 2048;
    private static volatile boolean corrigirTremor = true;
    private static volatile int ponto = PONTO_AGUA;
    private static volatile double forcaEmPe = 0.3;
    private static volatile int receber = 1;
    private static volatile double recuo = 0.15;
    private static volatile String mapaInfo = "";
    private static volatile boolean corpos = true;
    private static volatile boolean veiculos = true;
    private static volatile boolean arvores = true;
    private static volatile boolean zumbisCompletos = false;
    private static volatile double corpoPixels = 4.0;
    private static volatile double copaPasso = 0.1;
    private static volatile int corposMax;
    private static volatile boolean canteiros = true;
    private static volatile boolean copaForcar;
    private static volatile boolean copiaCheia;
    private static volatile boolean copaUmAlvo = true;
    private static volatile boolean arvorePe = true;
    private static volatile boolean solEstavel = true;
    private static volatile boolean solLiso = true;
    private static volatile boolean misturaTempo = true;
    private static volatile boolean semGatherTeste;
    private static volatile String salFrio = "";
    private static volatile boolean variantesTeste;
    private static volatile boolean recusaTeste;
    private static volatile boolean shaderTeste;
    private static int recusasSeguidas;
    private static long recusaInicio;
    private static long recusaUltima;
    static final int RECUSAS_PARA_AVISO = 120;
    static final long RECUSA_PERSISTENTE_NS = 10_000_000_000L;
    private static final long RECUSA_INTERVALO_NS = 1_000_000_000L;
    private static volatile boolean leituraTela;
    private static volatile boolean penumbraLeve;
    private static volatile boolean recorte = true;
    private static volatile boolean corposDesenhar = true;
    private static volatile boolean paletaBloco = true;
    private static volatile boolean grossoParcial = true;
    private static volatile boolean moitas = true;
    private static volatile int capim = 1;
    private static volatile double capimForca = 0.5;
    private static volatile double capimZoomMax = 1.5;
    private static volatile String camadas = "";
    private static volatile boolean lua = true;
    private static volatile double luaPenumbra = 2.5;
    private static volatile int luzesSombra = 4;
    private static volatile double luzesForca = 0.85;
    private static volatile double luzesEscala = 1.0;
    private static volatile double luzesQueda = 1.0;
    private static volatile int luzesResolucao = 1024;
    private static volatile int luzesCorposMax = 16;
    private static volatile boolean luzesSuave = true;
    private static volatile boolean lanternaDono = true;
    private static volatile double luzesSolMax = 0.25;
    private static volatile boolean luzesParadas = true;
    private static volatile boolean luzesRelevo = true;
    private static volatile boolean luzesCopa = true;
    private static volatile boolean luzesVegetacao = true;
    private static volatile boolean luzesCercas = true;
    private static volatile boolean luzesTelas = true;
    private static volatile boolean luzesTelasTocha = false;
    private static volatile boolean luzesCache = true;
    private static volatile boolean helicoptero = true;
    private static volatile double helicopteroAltura = 8.0;
    private static volatile double helicopteroRotor = 0.30;
    private static volatile double helicopteroForca = 0.85;
    private static volatile double helicopteroBorda = 0.94;
    private static volatile int helicopteroVoo;
    private static volatile int helicopteroMira = 5;
    private static volatile String luzesInfo = "";
    private static volatile boolean solJanela = true;
    private static volatile boolean luarJanela = false;
    private static volatile double janelaBranco = 0.9;
    private static volatile double janelaMacia = 0.0;
    private static volatile double paredeIncidencia = 0.3;
    static final float MANCHA_VEICULO_CONTATO = 0.3f;
    private static volatile boolean manchaVeiculo;
    private static volatile boolean manchaDesenhada = true;
    private static volatile boolean luzesExcluirVeiculo = true;
    private static volatile boolean paredePlano = true;
    private static volatile boolean paradaNova = true;
    private static volatile String dentroInfo = "";
    static final AtomicLong ganchos = new AtomicLong();
    static final AtomicLong desenhos = new AtomicLong();
    static final AtomicLong recusas = new AtomicLong();
    static final AtomicLong invalidacoes = new AtomicLong();
    static final AtomicLong mapasDesenhados = new AtomicLong();
    static final AtomicLong chunksColetados = new AtomicLong();
    static final AtomicLong chunksAlterados = new AtomicLong();
    static final AtomicLong errosAnteriores = new AtomicLong();

    private SMBShadowEstado() {
    }

    public static boolean ligado() {
        return ligado && !falhou;
    }

    public static int geracao() {
        return geracao;
    }

    static void refazer() {
        synchronized (TRAVA) {
            geracao++;
        }
    }

    public static boolean solJanela() {
        return solJanela;
    }

    public static void solJanela(boolean valor) {
        solJanela = valor;
    }

    public static boolean luarJanela() {
        return luarJanela;
    }

    public static void luarJanela(boolean valor) {
        luarJanela = valor;
    }

    public static double janelaBranco() {
        return janelaBranco;
    }

    public static void janelaBranco(double valor) {
        janelaBranco = Math.max(0.5, Math.min(1.0, valor));
    }

    public static boolean paredePlano() {
        return paredePlano;
    }

    public static void paredePlano(boolean valor) {
        paredePlano = valor;
    }

    public static boolean manchaVeiculo() {
        return manchaVeiculo;
    }

    public static boolean luzesExcluirVeiculo() {
        return luzesExcluirVeiculo;
    }

    public static void luzesExcluirVeiculo(boolean valor) {
        luzesExcluirVeiculo = valor;
    }

    public static boolean manchaDesenhada() {
        return manchaDesenhada;
    }

    public static void manchaDesenhada(boolean valor) {
        manchaDesenhada = valor;
    }

    public static void manchaVeiculo(boolean valor) {
        manchaVeiculo = valor;
    }

    public static double paredeIncidencia() {
        return paredeIncidencia;
    }

    public static void paredeIncidencia(double valor) {
        paredeIncidencia = Math.max(0.01, Math.min(1.0, valor));
    }

    public static double janelaMacia() {
        return janelaMacia;
    }

    public static void janelaMacia(double valor) {
        janelaMacia = Math.max(0.0, Math.min(1.0, valor));
    }

    public static boolean paradaNova() {
        return paradaNova;
    }

    public static void paradaNova(boolean valor) {
        if (paradaNova != valor) {
            paradaNova = valor;
            refazer();
        }
    }

    static void dentroInfo(String valor) {
        dentroInfo = valor;
    }

    public static void ligar(boolean valor) {
        synchronized (TRAVA) {
            if (ligado != valor) {
                ligado = valor;
                geracao++;
            }
        }
    }

    public static int modo() {
        return modo;
    }

    public static boolean comSombra(int m) {
        return m == MODO_SOMBRA || m == MODO_MAPA || m == MODO_MASCARA || m == MODO_LUZES || m == MODO_CAMINHO;
    }

    public static void modo(int valor) {
        modo = valor;
    }

    public static boolean consumirMedir() {
        if (!medirPedido) {
            return false;
        }
        medirPedido = false;
        return true;
    }

    public static void pedirMedida() {
        medirPedido = true;
    }

    public static boolean medidaPendente() {
        return medirPedido;
    }

    public static void medidas(String valor) {
        medidas = valor == null ? "" : valor;
    }

    public static double intensidade() {
        return intensidade;
    }

    public static void intensidade(double valor) {
        intensidade = Math.max(0.0, Math.min(1.0, valor));
    }

    public static double intensidadeBaixa() {
        return intensidadeBaixa;
    }

    public static void intensidadeBaixa(double valor) {
        intensidadeBaixa = Math.max(0.0, Math.min(1.0, valor));
    }

    public static double elevacaoAlta() {
        return elevacaoAlta;
    }

    public static double elevacaoBaixa() {
        return elevacaoBaixa;
    }

    public static void elevacoes(double baixa, double alta) {
        elevacaoBaixa = Math.max(0.0, Math.min(89.0, baixa));
        elevacaoAlta = Math.max(elevacaoBaixa + 1.0, Math.min(90.0, alta));
    }

    public static double penumbra() {
        return penumbra;
    }

    public static void penumbra(double valor) {
        penumbra = Math.max(0.0, Math.min(0.6, valor));
    }

    public static boolean rasteiro() {
        return rasteiro;
    }

    public static void rasteiro(boolean valor) {
        rasteiro = valor;
    }

    public static double rasteiroCheio() {
        return rasteiroCheio;
    }

    public static double rasteiroEmPe() {
        return rasteiroEmPe;
    }

    public static double rasteiroTeto() {
        return rasteiroTeto;
    }

    public static void rasteiroAlturas(double cheio, double emPe, double teto) {
        rasteiroCheio = Math.max(0.0, Math.min(2.0, cheio));
        rasteiroEmPe = Math.max(rasteiroCheio + 0.01, Math.min(3.0, emPe));
        rasteiroTeto = Math.max(0.0, Math.min(4.0, teto));
    }

    public static double finoDe() {
        return finoDe;
    }

    public static double finoAte() {
        return finoAte;
    }

    public static void fino(double de, double ate) {
        finoDe = Math.max(0.0, Math.min(0.95, de));
        finoAte = Math.max(finoDe + 0.01, Math.min(1.0, ate));
    }

    public static double densidadeVeu() {
        return densidadeVeu;
    }

    public static void densidadeVeu(double valor) {
        densidadeVeu = Math.max(0.0, Math.min(1.0, valor));
    }

    public static double pontaPerda() {
        return pontaPerda;
    }

    public static double pontaPerto() {
        return pontaPerto;
    }

    public static double pontaLonge() {
        return pontaLonge;
    }

    public static void ponta(double perda, double perto, double longe) {
        pontaPerda = Math.max(0.0, Math.min(1.0, perda));
        pontaPerto = Math.max(0.0, Math.min(20.0, perto));
        pontaLonge = Math.max(pontaPerto + 0.1, Math.min(40.0, longe));
    }

    public static int resolucaoMapa() {
        return resolucaoMapa;
    }

    public static void resolucaoMapa(int valor) {
        resolucaoMapa = valor <= 1024 ? 1024 : valor <= 2048 ? 2048 : valor <= 3072 ? 3072 : 4096;
    }

    public static int ponto() {
        return ponto;
    }

    public static void ponto(int valor) {
        ponto = valor == PONTO_AGUA ? PONTO_AGUA : PONTO_FIM;
    }

    public static double forcaEmPe() {
        return forcaEmPe;
    }

    public static void forcaEmPe(double valor) {
        forcaEmPe = Math.max(0.0, Math.min(1.0, valor));
    }

    public static int receber() {
        return receber;
    }

    public static void receber(String valor) {
        receber = switch (valor.toLowerCase(java.util.Locale.ROOT)) {
            case "chao" -> 0;
            case "tudo" -> 2;
            default -> 1;
        };
    }

    public static double recuo() {
        return recuo;
    }

    public static void recuo(double valor) {
        recuo = Math.max(0.0, Math.min(4.0, valor));
    }

    public static boolean corpos() {
        return corpos;
    }

    public static void corpos(boolean valor) {
        corpos = valor;
    }

    public static boolean veiculos() {
        return veiculos;
    }

    public static void veiculos(boolean valor) {
        veiculos = valor;
    }

    public static boolean arvores() {
        return arvores;
    }

    public static void arvores(boolean valor) {
        arvores = valor;
    }

    public static boolean zumbisCompletos() {
        return zumbisCompletos;
    }

    public static void zumbisCompletos(boolean valor) {
        zumbisCompletos = valor;
    }

    public static double corpoPixels() {
        return corpoPixels;
    }

    public static void corpoPixels(double valor) {
        corpoPixels = Math.max(0.0, Math.min(64.0, valor));
    }

    public static boolean moitas() {
        return moitas;
    }

    public static void moitas(boolean valor) {
        moitas = valor;
    }

    public static void capim(String valor) {
        capim = switch (valor.toLowerCase(java.util.Locale.ROOT)) {
            case "nunca" -> 0;
            case "sempre" -> 2;
            default -> 1;
        };
    }

    public static boolean capimNoZoom(double zoom) {
        return capim == 2 || (capim == 1 && zoom >= 0.0 && zoom <= capimZoomMax);
    }

    public static double capimForca() {
        return capimForca;
    }

    public static void capimForca(double valor) {
        capimForca = Math.max(0.0, Math.min(1.0, valor));
    }

    static int opcoesVegetacao() {
        return (moitas ? 1 : 0) | (capim << 1) | (canteiros ? 8 : 0) | ((int) Math.round(capimForca * 100) << 4) | (arvorePe ? 1 << 12 : 0);
    }

    public static boolean canteiros() {
        return canteiros;
    }

    public static void canteiros(boolean valor) {
        canteiros = valor;
    }

    public static int corposMax() {
        return corposMax;
    }

    public static void corposMax(int valor) {
        corposMax = Math.max(0, Math.min(4096, valor));
    }

    public static boolean copiaCheia() {
        return copiaCheia;
    }

    public static void copiaCheia(boolean valor) {
        copiaCheia = valor;
    }

    public static boolean penumbraLeve() {
        return penumbraLeve;
    }

    public static void penumbraLeve(boolean valor) {
        penumbraLeve = valor;
    }

    public static boolean arvorePe() {
        return arvorePe;
    }

    public static void arvorePe(boolean valor) {
        arvorePe = valor;
    }

    static boolean variantesTeste() {
        return variantesTeste;
    }

    public static void variantesTeste(boolean valor) {
        variantesTeste = valor;
    }

    static String salFrio() {
        return salFrio;
    }

    public static void testeFrio(boolean valor) {
        salFrio = valor ? "SMB_FRIO_" + Long.toHexString(System.nanoTime()) : "";
    }

    public static boolean semGatherTeste() {
        return semGatherTeste;
    }

    public static void semGatherTeste(boolean valor) {
        semGatherTeste = valor;
    }

    public static boolean recusaTeste() {
        return recusaTeste;
    }

    public static void recusaTeste(boolean valor) {
        recusaTeste = valor;
    }

    public static boolean shaderTeste() {
        return shaderTeste;
    }

    public static void shaderTeste(boolean valor) {
        shaderTeste = valor;
    }

    static void zerarFalha() {
        synchronized (TRAVA) {
            falhou = false;
            falhaAvisada = false;
            motivoFalha = "";
            tipoFalha = "";
            recusasSeguidas = 0;
            geracao++;
        }
    }

    public static boolean solLiso() {
        return solLiso;
    }

    public static boolean misturaTempo() {
        return solLiso && misturaTempo;
    }

    public static void misturaTempo(boolean valor) {
        misturaTempo = valor;
    }

    public static void solLiso(boolean valor) {
        solLiso = valor;
    }

    public static boolean solEstavel() {
        return solEstavel;
    }

    public static void solEstavel(boolean valor) {
        solEstavel = valor;
    }

    public static boolean leituraTela() {
        return leituraTela;
    }

    public static void leituraTela(boolean valor) {
        leituraTela = valor;
    }

    public static boolean copaUmAlvo() {
        return copaUmAlvo;
    }

    public static void copaUmAlvo(boolean valor) {
        copaUmAlvo = valor;
    }

    public static boolean recorte() {
        return recorte;
    }

    public static void recorte(boolean valor) {
        recorte = valor;
    }

    public static boolean corposDesenhar() {
        return corposDesenhar;
    }

    public static void corposDesenhar(boolean valor) {
        corposDesenhar = valor;
    }

    public static boolean paletaBloco() {
        return paletaBloco;
    }

    public static void paletaBloco(boolean valor) {
        paletaBloco = valor;
    }

    public static boolean grossoParcial() {
        return grossoParcial;
    }

    public static void grossoParcial(boolean valor) {
        grossoParcial = valor;
    }

    public static boolean copaForcar() {
        return copaForcar;
    }

    public static void copaForcar(boolean valor) {
        copaForcar = valor;
    }

    public static double copaPasso() {
        return copaPasso;
    }

    public static void copaPasso(double valor) {
        copaPasso = Math.max(0.0, Math.min(2.0, valor));
    }

    static void camadas(String valor) {
        camadas = valor;
    }

    public static boolean lua() {
        return lua;
    }

    public static void lua(boolean valor) {
        lua = valor;
    }

    public static double luaPenumbra() {
        return luaPenumbra;
    }

    public static void luaPenumbra(double valor) {
        luaPenumbra = Math.max(1.0, Math.min(6.0, valor));
    }

    public static int luzesSombra() {
        return luzesSombra;
    }

    public static void luzesSombra(int valor) {
        luzesSombra = valor <= 0 ? 0 : valor <= 2 ? 2 : valor <= 4 ? 4 : 8;
    }

    public static double luzesForca() {
        return luzesForca;
    }

    public static void luzesForca(double valor) {
        luzesForca = Math.max(0.0, Math.min(1.0, valor));
    }

    public static double luzesEscala() {
        return luzesEscala;
    }

    public static void luzesEscala(double valor) {
        luzesEscala = Math.max(0.05, Math.min(8.0, valor));
    }

    public static double luzesQueda() {
        return luzesQueda;
    }

    public static void luzesQueda(double valor) {
        luzesQueda = Math.max(0.5, Math.min(4.0, valor));
    }

    public static int luzesResolucao() {
        return luzesResolucao;
    }

    public static void luzesResolucao(int valor) {
        luzesResolucao = valor <= 512 ? 512 : valor <= 1024 ? 1024 : 2048;
    }

    public static int luzesCorposMax() {
        return luzesCorposMax;
    }

    public static void luzesCorposMax(int valor) {
        luzesCorposMax = Math.max(0, Math.min(256, valor));
    }

    public static boolean luzesSuave() {
        return luzesSuave;
    }

    public static void luzesSuave(boolean valor) {
        luzesSuave = valor;
    }

    public static boolean lanternaDono() {
        return lanternaDono;
    }

    public static void lanternaDono(boolean valor) {
        lanternaDono = valor;
    }

    public static double luzesSolMax() {
        return luzesSolMax;
    }

    public static void luzesSolMax(double valor) {
        luzesSolMax = Math.max(0.02, Math.min(1.0, valor));
    }

    public static boolean luzesCercas() {
        return luzesCercas;
    }

    public static void luzesCercas(boolean valor) {
        luzesCercas = valor;
    }

    public static boolean luzesTelas() {
        return luzesTelas;
    }

    public static boolean luzesTelasTocha() {
        return luzesTelasTocha;
    }

    public static void luzesTelasTocha(boolean valor) {
        luzesTelasTocha = valor;
    }

    public static void luzesTelas(boolean valor) {
        luzesTelas = valor;
    }

    public static boolean luzesVegetacao() {
        return luzesVegetacao;
    }

    public static void luzesVegetacao(boolean valor) {
        luzesVegetacao = valor;
    }

    public static boolean luzesCopa() {
        return luzesCopa;
    }

    public static void luzesCopa(boolean valor) {
        luzesCopa = valor;
    }

    public static boolean luzesCache() {
        return luzesCache;
    }

    public static void luzesCache(boolean valor) {
        luzesCache = valor;
    }

    public static boolean luzesRelevo() {
        return luzesRelevo;
    }

    public static void luzesRelevo(boolean valor) {
        luzesRelevo = valor;
    }

    public static boolean luzesParadas() {
        return luzesParadas;
    }

    public static void luzesParadas(boolean valor) {
        luzesParadas = valor;
    }

    public static boolean helicoptero() {
        return helicoptero;
    }

    public static void helicoptero(boolean valor) {
        helicoptero = valor;
    }

    public static double helicopteroAltura() {
        return helicopteroAltura;
    }

    public static void helicopteroAltura(double valor) {
        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException("helicopteroaltura");
        }
        helicopteroAltura = Math.max(4.0, Math.min(40.0, valor));
    }

    public static double helicopteroRotor() {
        return helicopteroRotor;
    }

    public static void helicopteroRotor(double valor) {
        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException("helicopterorotor");
        }
        helicopteroRotor = Math.max(0.0, Math.min(1.0, valor));
    }

    public static double helicopteroForca() {
        return helicopteroForca;
    }

    public static void helicopteroForca(double valor) {
        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException("helicopteroforca");
        }
        helicopteroForca = Math.max(0.0, Math.min(1.0, valor));
    }

    public static int helicopteroMira() {
        return helicopteroMira;
    }

    public static void helicopteroMira(String valor) {
        helicopteroMira = switch (valor.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "a" -> 0;
            case "b" -> 1;
            case "c" -> 2;
            case "d" -> 3;
            case "f" -> 5;
            default -> throw new IllegalArgumentException("helicopteromira=a|b|c|d|f");
        };
    }

    public static int helicopteroVoo() {
        return helicopteroVoo;
    }

    public static boolean helicopteroVooProprio() {
        return helicopteroVoo == 2;
    }

    public static void helicopteroVoo(String valor) {
        helicopteroVoo = switch (valor.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "mira" -> 0;
            case "colado" -> 1;
            case "proprio" -> 2;
            default -> throw new IllegalArgumentException("helicopterovoo=mira|colado|proprio");
        };
    }

    public static double helicopteroBorda() {
        return helicopteroBorda;
    }

    public static void helicopteroBorda(double valor) {
        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException("helicopteroborda");
        }
        helicopteroBorda = Math.max(0.05, Math.min(2.0, valor));
    }

    static void luzesInfo(String valor) {
        luzesInfo = valor;
    }

    public static boolean corrigirTremor() {
        return corrigirTremor;
    }

    public static void corrigirTremor(boolean valor) {
        corrigirTremor = valor;
    }

    static void copia(String valor) {
        copia = valor;
    }

    static void shader(String valor) {
        shader = valor;
    }

    static void luz(String valor) {
        luz = valor;
    }

    static void mapaInfo(String valor) {
        mapaInfo = valor;
    }

    static void recusar(String motivo) {
        recusas.incrementAndGet();
        if (!motivo.equals(ultimaRecusa)) {
            ultimaRecusa = motivo;
            System.out.println("[SMB SHADOW] recusa: " + motivo);
        }
        if (motivo.startsWith("luzes_") || motivo.equals("vista_invalida")) {
            return;
        }
        String persistente = null;
        synchronized (TRAVA) {
            long agora = System.nanoTime();
            if (recusasSeguidas == 0 || agora - recusaUltima > RECUSA_INTERVALO_NS) {
                recusasSeguidas = 0;
                recusaInicio = agora;
            }
            recusasSeguidas++;
            recusaUltima = agora;
            if (!falhou && recusasSeguidas >= RECUSAS_PARA_AVISO && agora - recusaInicio >= RECUSA_PERSISTENTE_NS) {
                persistente = motivo;
            }
        }
        if (persistente != null) {
            System.out.println("[SMB SHADOW] recusa persistente: " + persistente + " em " + recusasSeguidas + " quadros seguidos sem desenhar");
            falhar("recusa", new IllegalStateException("recusa_persistente_" + persistente));
        }
    }

    static void desenhou() {
        synchronized (TRAVA) {
            recusasSeguidas = 0;
        }
    }

    static void falhar(String onde, Throwable erro) {
        synchronized (TRAVA) {
            if (falhou) {
                return;
            }
            falhou = true;
            geracao++;
            motivoFalha = onde + ":" + erro.getClass().getSimpleName() + ":" + erro.getMessage();
            tipoFalha = "recusa".equals(onde) ? "recusa" : daPlaca(erro) ? "placa" : "interno";
        }
        System.out.println("[SMB SHADOW] desligado nesta sessao (" + tipoFalha + "): " + motivoFalha);
    }

    static boolean daPlaca(Throwable erro) {
        for (Throwable e = erro; e != null; e = e.getCause()) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            if (m.contains("_gl_") || m.startsWith("copia_fbo_incompleto") || m.startsWith("shadow_restore_failed")
                    || m.startsWith("shader_compile_") || m.startsWith("shader_link_") || m.startsWith("requer_opengl_33")
                    || m.contains("_fbo_incompleto") || e.getClass().getName().startsWith("org.lwjgl.")) {
                return true;
            }
        }
        return false;
    }

    static String falhaParaAvisar() {
        synchronized (TRAVA) {
            if (!falhou || falhaAvisada) {
                return "";
            }
            falhaAvisada = true;
            return tipoFalha + "|" + motivoFalha;
        }
    }

    static void rearmarAviso() {
        synchronized (TRAVA) {
            falhaAvisada = false;
        }
    }

    public static String status() {
        StringBuilder s = new StringBuilder(512);
        s.append("ligado=").append(ligado);
        s.append(";falhou=").append(falhou);
        if (falhou) {
            s.append(";motivo=").append(motivoFalha);
        }
        s.append(";modo=").append(modo);
        s.append(";ganchos=").append(ganchos.get());
        s.append(";desenhos=").append(desenhos.get());
        s.append(";recusas=").append(recusas.get());
        s.append(";ultimaRecusa=").append(ultimaRecusa);
        s.append(";invalidacoes=").append(invalidacoes.get()).append(":").append(SMBShadowInvalidacao.tipos());
        s.append(";chunksColetados=").append(chunksColetados.get()).append(":alterados").append(chunksAlterados.get())
                .append(":vegetacaoFora").append(SMBShadowMundo.VEGETACAO_FORA.get());
        s.append(";errosGlAnteriores=").append(errosAnteriores.get());
        s.append(";mapas=").append(mapasDesenhados.get());
        s.append(";copia=").append(copia);
        s.append(";shader=").append(shader);
        s.append(";luz=").append(luz);
        s.append(";ceu=").append(SMBShadowLuz.texto());
        s.append(";ceuAtualizadoEmMs=").append(SMBShadowLuz.atualizadoEmMs());
        s.append(";altura_andar=").append(SMBShadowConta.ANDAR);
        s.append(";intensidade=").append(intensidade).append(":baixa").append(intensidadeBaixa)
                .append(":elev").append(elevacaoBaixa).append("-").append(elevacaoAlta).append(";penumbra=").append(penumbra)
                .append(";veu=").append(densidadeVeu)
                .append(";rasteiro=").append(rasteiro).append(":").append(rasteiroCheio).append("-").append(rasteiroEmPe).append(":teto").append(rasteiroTeto)
                .append(";fino=").append(finoDe).append("-").append(finoAte).append(";resolucao=").append(resolucaoMapa).append(";ponta=").append(pontaPerda).append(":").append(pontaPerto).append("-").append(pontaLonge);
        s.append(";empe=").append(forcaEmPe);
        s.append(";receber=").append(receber == 0 ? "chao" : receber == 2 ? "tudo" : "projetada");
        s.append(";recuo=").append(recuo);
        s.append(";ponto=").append(ponto == PONTO_AGUA ? "agua" : "fim");
        s.append(";resolucao=").append(resolucaoMapa);
        s.append(";mapa=").append(mapaInfo);
        s.append(";camadas=").append(camadas);
        s.append(";familias=corpos:").append(corpos).append(":veiculos:").append(veiculos).append(":arvores:").append(arvores)
                .append(":zumbisCompletos:").append(zumbisCompletos).append(":corpoPixels:").append(corpoPixels).append(":corposMax:").append(corposMax).append(":canteiros:").append(canteiros).append(":copaPasso:").append(copaPasso)
                .append(":moitas:").append(moitas).append(":capim:").append(capim == 0 ? "nunca" : capim == 2 ? "sempre" : "perto")
                .append(":capimForca:").append(capimForca).append(":recorte:").append(recorte).append(":corposDesenhar:").append(corposDesenhar)
                .append(":paleta:").append(paletaBloco ? "bloco" : "uniforme").append(":grossoParcial:").append(grossoParcial);
        s.append(";lua=").append(lua).append(":penumbra").append(luaPenumbra);
        s.append(";luzes=sombra").append(luzesSombra).append(":forca").append(luzesForca).append(":escala").append(luzesEscala)
                .append(":queda").append(luzesQueda).append(":resolucao").append(luzesResolucao).append(":corposMax").append(luzesCorposMax)
                .append(":suave").append(luzesSuave).append(":lanternaDono").append(lanternaDono).append(":manchaVeiculo").append(manchaVeiculo).append(":manchaDesenhada").append(manchaDesenhada).append(":excluirVeiculo").append(luzesExcluirVeiculo).append(":solMax").append(luzesSolMax).append(":paradas").append(luzesParadas).append(":relevo").append(luzesRelevo).append(":copa").append(luzesCopa).append(":vegetacao").append(luzesVegetacao).append(":cercas").append(luzesCercas).append(":telas").append(luzesTelas).append(":telasTocha").append(luzesTelasTocha).append(":cache").append(luzesCache)
                .append(":").append(SMBShadowLuzes.texto()).append(":").append(luzesInfo);
        s.append(";heli=").append(helicoptero).append(":alturaAlvo").append(helicopteroAltura).append(":rotor").append(helicopteroRotor).append(":forca").append(helicopteroForca).append(":borda").append(helicopteroBorda).append(":voo").append(helicopteroVoo == 0 ? "mira" : helicopteroVoo == 1 ? "colado" : "proprio").append(":perfil").append((char) ('A' + helicopteroMira)).append(":").append(SMBShadowHeli.texto());
        s.append(";janela=sol").append(solJanela).append(":lua").append(luarJanela).append(":branco").append(janelaBranco).append(":macia").append(janelaMacia)
                .append(":parada").append(paradaNova ? "nova" : "antiga").append(":").append(dentroInfo);
        s.append(";").append(SMBShadowProgramas.texto());
        s.append(";").append(SMBShadowMedidor.texto());
        s.append(";medidas=").append(medidas);
        return s.toString();
    }
}
