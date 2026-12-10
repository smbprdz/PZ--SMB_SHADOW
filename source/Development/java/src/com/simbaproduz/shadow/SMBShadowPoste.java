package com.simbaproduz.shadow;

import java.util.Set;

final class SMBShadowPoste {
    private static final Deslocamento NENHUM = new Deslocamento(0.0f, 0.0f, 0.0f);

    enum Familia {
        SIMPLES(38f), DUPLO(34f);

        final float primeiraLinhaBase;

        Familia(float primeiraLinhaBase) {
            this.primeiraLinhaBase = primeiraLinhaBase;
        }
    }

    enum Parte {
        BASE(Familia.SIMPLES, true, NENHUM),
        TOPO_NORTE(Familia.SIMPLES, false, new Deslocamento(0.1988f, 0.2061f, 0f)),
        TOPO_VARIANTE_9(Familia.SIMPLES, false, new Deslocamento(0.2048713f, 0.2080423f, 0f)),
        TOPO_VARIANTE_10(Familia.SIMPLES, false, new Deslocamento(0.2102022f, 0.2102022f, 0f)),
        TOPO_OESTE(Familia.SIMPLES, false, new Deslocamento(0.2042f, 0.2094f, 0f)),
        BASE_DUPLA(Familia.DUPLO, true, NENHUM),
        TOPO_DUPLO(Familia.DUPLO, false, new Deslocamento(0f, 0f, 0.048f));

        final Familia familia;
        final boolean base;
        final Deslocamento deslocamento;

        Parte(Familia familia, boolean base, Deslocamento deslocamento) {
            this.familia = familia;
            this.base = base;
            this.deslocamento = deslocamento;
        }
    }

    record Posicao(int x, int y, int z, Familia familia) {
    }

    record Deslocamento(float x, float y, float prolongamentoHaste) {
    }

    private SMBShadowPoste() {
    }

    static Parte parte(String nome) {
        return switch (nome) {
            case "lighting_outdoor_01_16" -> Parte.BASE;
            case "lighting_outdoor_01_8" -> Parte.TOPO_NORTE;
            case "lighting_outdoor_01_9" -> Parte.TOPO_VARIANTE_9;
            case "lighting_outdoor_01_10" -> Parte.TOPO_VARIANTE_10;
            case "lighting_outdoor_01_11" -> Parte.TOPO_OESTE;
            case "lighting_outdoor_01_17", "lighting_outdoor_01_on_17" -> Parte.BASE_DUPLA;
            case "lighting_outdoor_01_18", "lighting_outdoor_01_19" -> Parte.TOPO_DUPLO;
            case null, default -> null;
        };
    }

    static float primeiraLinhaBase(Parte parte, int x, int y, int z, Set<Posicao> topos) {

        return parte != null && parte.base && topos.contains(new Posicao(x, y, z + 1, parte.familia))
                ? parte.familia.primeiraLinhaBase : 0f;
    }

    static Deslocamento ajustar(Parte parte, int x, int y, int z, Set<Posicao> bases) {
        if (parte == null || parte.base || !bases.contains(new Posicao(x, y, z - 1, parte.familia))) {
            return NENHUM;
        }
        return parte.deslocamento;
    }
}
