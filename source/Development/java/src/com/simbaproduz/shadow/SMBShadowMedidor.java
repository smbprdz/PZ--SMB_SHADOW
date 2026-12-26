package com.simbaproduz.shadow;

import java.util.Locale;

final class SMBShadowMedidor {
    static final int GANCHO = 0;
    static final int COLETA = 1;
    static final int DESENHADOR = 2;
    static final int GPU_ESTATICO = 3;
    static final int GPU_DINAMICO = 4;
    static final int GPU_COPIA = 5;
    static final int GPU_RESOLVER = 6;
    static final int GPU_COPA = 7;
    static final int GPU_AUXILIAR = 8;
    static final int CORPOS = 9;
    static final int GPU_GROSSO = 10;
    static final int GPU_LUZES = 11;
    static final int LUZES_CPU = 12;
    static final int MAPA_CPU = 13;
    static final int GPU_MISTURA = 14;
    private static final String[] NOMES = {"gancho", "coleta", "desenhador", "gpuEstatico", "gpuDinamico", "gpuCopia", "gpuResolver",
        "gpuCopa", "gpuMascaraCorpos", "corposCpu", "gpuGrosso", "gpuLuzes", "luzesCpu", "mapaCpu", "gpuResolverMistura"};
    private static final int N = NOMES.length;

    private static volatile boolean ligado;
    private static final double[] SOMA = new double[N];
    private static final long[] CONTA = new long[N];
    private static final double[] PIOR = new double[N];
    private static final double[] ULTIMO = new double[N];
    private static volatile long chamadasEstatico;
    private static volatile long triangulosEstatico;
    private static volatile long pontosEstatico;
    private static volatile long desenhadosEstatico;
    private static volatile long fatiasEstatico;
    private static volatile long chamadasResolver;
    private static volatile long triangulosResolver;
    private static volatile long vram;
    private static volatile String vramPartes = "";
    private static volatile long alocacoesPool;
    private static volatile long fatiasAcima2ms;

    private SMBShadowMedidor() {
    }

    static boolean ligado() {
        return ligado;
    }

    static void ligar(boolean valor) {
        ligado = valor;
        if (valor) {
            zerar();
        }
    }

    static synchronized void zerar() {
        SMBShadowLuzes.zerarMedidas();
        for (int i = 0; i < N; i++) {
            SOMA[i] = 0;
            CONTA[i] = 0;
            fatiasAcima2ms = 0;
            PIOR[i] = 0;
            ULTIMO[i] = 0;
        }
    }

    static synchronized void somar(int parte, double microssegundos) {
        SOMA[parte] += microssegundos;
        CONTA[parte]++;
        ULTIMO[parte] = microssegundos;
        if (microssegundos > PIOR[parte]) {
            PIOR[parte] = microssegundos;
        }
    }

    static void estatico(long chamadas, long triangulos, long pontos, long fatias, long desenhados) {
        desenhadosEstatico = desenhados;
        chamadasEstatico = chamadas;
        triangulosEstatico = triangulos;
        pontosEstatico = pontos;
        fatiasEstatico = fatias;
    }

    static void resolver(long chamadas, long triangulos) {
        chamadasResolver = chamadas;
        triangulosResolver = triangulos;
    }

    static void vram(long bytes) {
        vram = bytes;
    }

    static void vramPartes(String texto) {
        vramPartes = texto;
    }

    static void fatiaAcima2ms() {
        fatiasAcima2ms++;
    }

    static void alocouPool() {
        alocacoesPool++;
    }

    static synchronized String texto() {
        StringBuilder s = new StringBuilder(512);
        s.append("medicao=").append(ligado);
        for (int i = 0; i < N; i++) {
            double media = CONTA[i] == 0 ? 0 : SOMA[i] / CONTA[i];
            s.append(String.format(Locale.ROOT, ";%sUs=med%.1f:pior%.1f:ult%.1f:n%d", NOMES[i], media, PIOR[i], ULTIMO[i], CONTA[i]));
        }
        s.append(";estatico=chamadas").append(chamadasEstatico).append(":tri").append(triangulosEstatico)
                .append(":pontos").append(pontosEstatico).append(":fatias").append(fatiasEstatico).append(":desenhados").append(desenhadosEstatico);
        s.append(";resolver=chamadas").append(chamadasResolver).append(":tri").append(triangulosResolver);
        s.append(";vramBytes=").append(vram);
        s.append(";vramPartes=").append(vramPartes);
        s.append(";poolAlocacoes=").append(alocacoesPool);
        s.append(";fatiasAcima2ms=").append(fatiasAcima2ms);
        return s.toString();
    }
}
