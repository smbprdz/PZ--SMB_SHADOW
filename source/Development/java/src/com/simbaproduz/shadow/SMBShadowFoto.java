package com.simbaproduz.shadow;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import zombie.core.Core;
import zombie.core.SpriteRenderer;
import zombie.core.textures.TextureDraw;
import zombie.iso.IsoCamera;

final class SMBShadowFoto {
    enum Ajuste {
        EXPOSICAO("exposure", -3, 3, 0, 0.1),
        CONTRASTE("contrast", 0.05),
        PIVO("pivot", 0.2, 0.8, 0.46, 0.01),
        REALCES("highlights", 0.01),
        SOMBRAS("shadows", 0.01),
        BRANCOS("whites", 0.01),
        PRETOS("blacks", 0.01),
        TEMPERATURA("temperature", 0.05),
        MATIZ("tint", 0.01),
        SATURACAO("saturation", 0.05),
        VIBRACAO("vibrance", 0.01),
        LIFT_H("lift_h", 0, 360, 0, 1),
        LIFT_S("lift_s", 0, 1, 0, 0.01),
        LIFT_L("lift_l", 0.01),
        GAMMA_H("gamma_h", 0, 360, 0, 1),
        GAMMA_S("gamma_s", 0, 1, 0, 0.01),
        GAMMA_L("gamma_l", 0.01),
        GAIN_H("gain_h", 0, 360, 0, 1),
        GAIN_S("gain_s", 0, 1, 0, 0.01),
        GAIN_L("gain_l", 0.01),
        HSL_RED_H("hsl_red_h", 0.01),
        HSL_RED_S("hsl_red_s", 0.01),
        HSL_RED_L("hsl_red_l", 0.01),
        HSL_ORANGE_H("hsl_orange_h", 0.01),
        HSL_ORANGE_S("hsl_orange_s", 0.01),
        HSL_ORANGE_L("hsl_orange_l", 0.01),
        HSL_YELLOW_H("hsl_yellow_h", 0.01),
        HSL_YELLOW_S("hsl_yellow_s", 0.01),
        HSL_YELLOW_L("hsl_yellow_l", 0.01),
        HSL_GREEN_H("hsl_green_h", 0.01),
        HSL_GREEN_S("hsl_green_s", 0.01),
        HSL_GREEN_L("hsl_green_l", 0.01),
        HSL_CYAN_H("hsl_cyan_h", 0.01),
        HSL_CYAN_S("hsl_cyan_s", 0.01),
        HSL_CYAN_L("hsl_cyan_l", 0.01),
        HSL_BLUE_H("hsl_blue_h", 0.01),
        HSL_BLUE_S("hsl_blue_s", 0.01),
        HSL_BLUE_L("hsl_blue_l", 0.01),
        HSL_PURPLE_H("hsl_purple_h", 0.01),
        HSL_PURPLE_S("hsl_purple_s", 0.01),
        HSL_PURPLE_L("hsl_purple_l", 0.01),
        HSL_MAGENTA_H("hsl_magenta_h", 0.01),
        HSL_MAGENTA_S("hsl_magenta_s", 0.01),
        HSL_MAGENTA_L("hsl_magenta_l", 0.01),
        DIV_SOMBRA_H("split_shadow_h", 0, 360, 210, 1),
        DIV_SOMBRA_S("split_shadow_s", 0, 1, 0, 0.01),
        DIV_REALCE_H("split_high_h", 0, 360, 40, 1),
        DIV_REALCE_S("split_high_s", 0, 1, 0, 0.01),
        DIV_EQUILIBRIO("split_balance", 0.01),
        DESBOTADO("fade", 0, 1, 0, 0.01),
        VINHETA("vignette", 0, 1, 0, 0.01),
        VINHETA_TAMANHO("vignette_size", 0.30, 1, 0.70, 0.01),
        VINHETA_SUAVIDADE("vignette_soft", 0, 1, 0.60, 0.01),
        GRAO("grain", 0, 1, 0, 0.01),
        GRAO_TAMANHO("grain_size", 1, 3, 1, 1),
        LUT_INTENSIDADE("lut_amount", 0, 1, 1, 0.01),
        PONTILHADO("dither", 0, 1, 0, 1);

        private final String id;
        private final double minimo;
        private final double maximo;
        private final double neutro;
        private final String faixa;

        Ajuste(String id, double passo) {
            this(id, -1, 1, 0, passo);
        }

        Ajuste(String id, double minimo, double maximo, double neutro, double passo) {
            this.id = id;
            this.minimo = minimo;
            this.maximo = maximo;
            this.neutro = neutro;
            this.faixa = minimo + ";" + maximo + ";" + neutro + ";" + passo;
        }

        boolean habilitaPasse() {
            return switch (this) {
                case PIVO, LIFT_H, GAMMA_H, GAIN_H, DIV_SOMBRA_H, DIV_REALCE_H, DIV_EQUILIBRIO,
                        VINHETA_TAMANHO, VINHETA_SUAVIDADE, GRAO_TAMANHO, LUT_INTENSIDADE -> false;
                default -> true;
            };
        }
    }

    enum Zona {
        LIFT("lift", Ajuste.LIFT_H, Ajuste.LIFT_S, Ajuste.LIFT_L),
        GAMMA("gamma", Ajuste.GAMMA_H, Ajuste.GAMMA_S, Ajuste.GAMMA_L),
        GAIN("gain", Ajuste.GAIN_H, Ajuste.GAIN_S, Ajuste.GAIN_L);

        private final String id;
        private final Ajuste angulo;
        private final Ajuste intensidade;
        private final Ajuste luminosidade;

        Zona(String id, Ajuste angulo, Ajuste intensidade, Ajuste luminosidade) {
            this.id = id;
            this.angulo = angulo;
            this.intensidade = intensidade;
            this.luminosidade = luminosidade;
        }
    }

    record Roda(float vermelho, float verde, float azul, float luminosidade) {
        private static final Roda NEUTRA = new Roda(0, 0, 0, 0);

        static Roda de(Cor cor, Zona zona) {
            return de(cor.valor(zona.angulo), cor.valor(zona.intensidade), cor.valor(zona.luminosidade));
        }

        static Roda de(float angulo, float intensidade, float luminosidade) {
            if (intensidade == 0) {
                return luminosidade == 0 ? NEUTRA : new Roda(0, 0, 0, luminosidade);
            }
            double rad = Math.toRadians(angulo % 360);
            double vermelho = Math.cos(rad);
            double verde = Math.cos(rad - Math.PI * 2 / 3);
            double azul = Math.cos(rad + Math.PI * 2 / 3);
            double luma = 0.2126 * vermelho + 0.7152 * verde + 0.0722 * azul;
            return new Roda((float) ((vermelho - luma) * intensidade), (float) ((verde - luma) * intensidade),
                    (float) ((azul - luma) * intensidade), luminosidade);
        }
    }

    static final class Cor {
        private final float[] valores;
        private final boolean neutra;
        private final float pivoLinear;
        private final Roda lift;
        private final Roda gamma;
        private final Roda gain;
        private final Roda divSombra;
        private final Roda divRealce;
        private final boolean hslAtivo;
        private final float[] hsl;
        private final SMBShadowFotoCurvas curvas;
        private final SMBShadowFotoTabela.Tabela tabela;

        private Cor(float[] valores, SMBShadowFotoCurvas curvas, SMBShadowFotoTabela.Tabela tabela) {
            this.valores = valores;
            this.curvas = curvas;
            this.tabela = tabela;
            boolean encontrouAjuste = false;
            for (Ajuste ajuste : AJUSTES) {
                if (ajuste.habilitaPasse() && valor(ajuste) != (float) ajuste.neutro) {
                    encontrouAjuste = true;
                    break;
                }
            }
            neutra = !encontrouAjuste && !curvas.ativa() && !tabelaAtiva();
            double deslocamento = valor(Ajuste.PIVO) - (float) Ajuste.PIVO.neutro;
            pivoLinear = (float) Math.pow(PIVO_BASE_SRGB + deslocamento / 1.055, 2.4);
            lift = Roda.de(this, Zona.LIFT);
            gamma = Roda.de(this, Zona.GAMMA);
            gain = Roda.de(this, Zona.GAIN);
            divSombra = Roda.de(valor(Ajuste.DIV_SOMBRA_H), valor(Ajuste.DIV_SOMBRA_S), 0);
            divRealce = Roda.de(valor(Ajuste.DIV_REALCE_H), valor(Ajuste.DIV_REALCE_S), 0);
            boolean usaHsl = false;
            for (int i = Ajuste.HSL_RED_H.ordinal(); i <= Ajuste.HSL_MAGENTA_L.ordinal(); i++) {
                usaHsl |= valores[i] != 0;
            }
            hslAtivo = usaHsl;
            hsl = usaHsl ? Arrays.copyOfRange(valores, Ajuste.HSL_RED_H.ordinal(), Ajuste.HSL_MAGENTA_L.ordinal() + 1) : null;
        }

        Cor com(Ajuste ajuste, float valor) {
            float[] copia = valores.clone();
            copia[ajuste.ordinal()] = valor;
            return new Cor(copia, curvas, tabela);
        }

        Cor com(Zona zona, float angulo, float intensidade) {
            float[] copia = valores.clone();
            copia[zona.angulo.ordinal()] = angulo;
            copia[zona.intensidade.ordinal()] = intensidade;
            return new Cor(copia, curvas, tabela);
        }

        Cor com(SMBShadowFotoCurvas novas) {
            return new Cor(valores, novas, tabela);
        }

        Cor com(SMBShadowFotoTabela.Tabela nova) {
            return new Cor(valores, curvas, nova);
        }

        boolean tabelaAtiva() {
            return tabela != null && valor(Ajuste.LUT_INTENSIDADE) != 0;
        }

        SMBShadowFotoCurvas curvas() {
            return curvas;
        }

        SMBShadowFotoTabela.Tabela tabela() {
            return tabela;
        }

        boolean hslAtivo() {
            return hslAtivo;
        }

        float[] hsl() {
            return hsl;
        }

        Roda divSombra() {
            return divSombra;
        }

        Roda divRealce() {
            return divRealce;
        }

        Roda roda(Zona zona) {
            return switch (zona) {
                case LIFT -> lift;
                case GAMMA -> gamma;
                case GAIN -> gain;
            };
        }

        float valor(Ajuste ajuste) {
            return valores[ajuste.ordinal()];
        }

        float pivoLinear() {
            return pivoLinear;
        }

        boolean neutra() {
            return neutra;
        }
    }

    private static final double PIVO_BASE_SRGB = Math.pow(0.18, 1.0 / 2.4);
    private static final Ajuste[] AJUSTES = Ajuste.values();
    private static final Map<String, Ajuste> POR_ID = Arrays.stream(AJUSTES)
            .collect(Collectors.toUnmodifiableMap(a -> a.id, Function.identity()));
    private static final Map<String, Zona> ZONAS = Arrays.stream(Zona.values())
            .collect(Collectors.toUnmodifiableMap(z -> z.id, Function.identity()));
    private static final String IDS = Arrays.stream(AJUSTES).map(a -> a.id).collect(Collectors.joining(";"));
    static final Cor NEUTRA = corNeutra();
    private static volatile Cor cor = NEUTRA;
    private static volatile boolean ligada;
    private static volatile int comparacao;
    private static volatile float divisao = 0.5f;
    private static String erroTabela = "";
    private static volatile String resultado = "sem_quadro";
    private static volatile long desenhados;
    private static final SMBShadowFotoGL GL = new SMBShadowFotoGL();
    private static final TextureDraw.GenericDrawer PASSE = new TextureDraw.GenericDrawer() {
        @Override
        public void render() {
            Cor atual = cor;
            if (!aplica(ligada, comparacao == 1, atual)) {
                return;
            }
            int jogador = SpriteRenderer.instance.getRenderingPlayerIndex();
            var mundo = jogador < 0 ? null : Core.getInstance().getOffscreenBuffer(jogador);
            try {
                if (mundo == null) {
                    resultado = "sem_fbo_do_mundo";
                } else {
                    if (atual.valor(Ajuste.VINHETA) != 0 || atual.valor(Ajuste.GRAO) != 0 || atual.valor(Ajuste.PONTILHADO) != 0) {
                        resultado = GL.desenhar(mundo.getBufferId(), mundo.getTexture().getWidthHW(),
                                mundo.getTexture().getHeightHW(), IsoCamera.getScreenWidth(jogador),
                                IsoCamera.getScreenHeight(jogador), atual, comparacao == 2 ? divisao : -1);
                    } else {
                        resultado = GL.desenhar(mundo.getBufferId(), mundo.getTexture().getWidthHW(),
                                mundo.getTexture().getHeightHW(), 0, 0, atual, comparacao == 2 ? divisao : -1);
                    }
                    if ("desenhado".equals(resultado)) {
                        desenhados++;
                    }
                }
            } catch (RuntimeException | LinkageError erro) {
                resultado = "falha_" + erro.getClass().getSimpleName();
                ligada = false;
                GL.liberar();
                System.out.println("[SMB SHADOW FOTO] filtro de foto desligado nesta sessao (" + resultado + "): " + erro.getMessage()
                        + "; as sombras seguem; feche e abra o jogo para usar o filtro de novo");
            }
        }
    };
    private static final TextureDraw.GenericDrawer LIMPEZA = new TextureDraw.GenericDrawer() {
        @Override
        public void render() {
            GL.liberar();
        }
    };

    private SMBShadowFoto() {
    }

    static void montar() {
        GL.montar();
    }

    private static Cor corNeutra() {
        float[] valores = new float[AJUSTES.length];
        for (Ajuste ajuste : AJUSTES) {
            valores[ajuste.ordinal()] = (float) ajuste.neutro;
        }
        return new Cor(valores, SMBShadowFotoCurvas.NEUTRA, null);
    }

    static boolean aplica(boolean ligada, boolean original, Cor cor) {
        return ligada && !original && !cor.neutra();
    }

    static void enfileirar() {
        if (aplica(ligada, comparacao == 1, cor) && !Core.safeMode) {
            SpriteRenderer.instance.drawGeneric(PASSE);
        }
    }

    static boolean ligar(boolean valor) {
        if (ligada && !valor) {
            ligada = false;
            comparacao = 0;
            SpriteRenderer.instance.drawGeneric(LIMPEZA);
        } else {
            ligada = valor;
        }
        return true;
    }

    static boolean ligada() {
        return ligada;
    }

    static boolean comparar(double modo) {
        if (modo != 0 && modo != 1 && modo != 2) {
            return false;
        }
        comparacao = (int) modo;
        return true;
    }

    static boolean divisao(double posicao) {
        if (!Double.isFinite(posicao) || posicao < 0 || posicao > 1) {
            return false;
        }
        divisao = (float) posicao;
        return true;
    }

    static String ids() {
        return IDS;
    }

    static String faixa(String id) {
        Ajuste ajuste = id == null ? null : POR_ID.get(id);
        return ajuste == null ? "" : ajuste.faixa;
    }

    static double ler(String id) {
        Ajuste ajuste = id == null ? null : POR_ID.get(id);
        return ajuste == null ? 0 : cor.valor(ajuste);
    }

    static boolean definir(String id, double valor) {
        Ajuste ajuste = id == null ? null : POR_ID.get(id);
        if (!aceita(ajuste, valor)) {
            return false;
        }
        float novo = (float) valor;
        Cor anterior = cor;
        if (anterior.valor(ajuste) != novo) {
            cor = anterior.com(ajuste, novo);
        }
        return true;
    }

    static boolean definirRoda(String id, double angulo, double intensidade) {
        Zona zona = id == null ? null : ZONAS.get(id);
        if (zona == null || !Double.isFinite(angulo) || !Double.isFinite(intensidade)
                || angulo < zona.angulo.minimo || angulo > zona.angulo.maximo
                || intensidade < zona.intensidade.minimo || intensidade > zona.intensidade.maximo) {
            return false;
        }
        cor = cor.com(zona, (float) angulo, (float) intensidade);
        return true;
    }

    private static boolean aceita(Ajuste ajuste, double valor) {
        return ajuste != null && Double.isFinite(valor) && valor >= ajuste.minimo
                && valor <= ajuste.maximo
                && ((ajuste != Ajuste.GRAO_TAMANHO && ajuste != Ajuste.PONTILHADO) || valor == Math.rint(valor));
    }

    static boolean curva(String canal, String pontos) {
        if (pontos == null) {
            return false;
        }
        SMBShadowFotoCurvas novas = cor.curvas().com(canal, pontos);
        if (novas == null) {
            return false;
        }
        cor = cor.com(novas);
        return true;
    }

    static String curvaLer(String canal) {
        return cor.curvas().ler(canal);
    }

    static String curvaAmostras(String canal) {
        return cor.curvas().amostras(canal);
    }

    static boolean tabela(String nome) {
        try {
            cor = cor.com(nome.isEmpty() ? null : SMBShadowFotoTabela.abrir(nome));
            erroTabela = "";
            return true;
        } catch (IOException erro) {
            erroTabela = erro.getMessage();
            return false;
        }
    }

    static String nomeTabela() {
        return cor.tabela() == null ? "" : cor.tabela().nome();
    }

    static String erroTabela() {
        return erroTabela;
    }

    static String estado() {
        var dados = new StringBuilder("versao=2\n");
        Cor atual = cor;
        for (Ajuste ajuste : AJUSTES) {
            dados.append(ajuste.id).append('=').append(Float.toString(atual.valor(ajuste))).append('\n');
        }
        for (int i = 0; i < SMBShadowFotoCurvas.CANAIS.length(); i++) {
            String canal = SMBShadowFotoCurvas.CANAIS.substring(i, i + 1);
            dados.append("curva_").append(canal).append('=').append(atual.curvas().ler(canal)).append('\n');
        }
        dados.append("tabela=").append(atual.tabela() == null ? "" : atual.tabela().nome()).append('\n');
        return dados.toString();
    }

    static String carregar(String texto) {
        if (texto == null || texto.length() > 16384) {
            return "formato";
        }
        var erros = new ArrayList<String>();
        var vistos = new HashSet<String>();
        float[] valores = NEUTRA.valores.clone();
        SMBShadowFotoCurvas curvas = SMBShadowFotoCurvas.NEUTRA;
        SMBShadowFotoTabela.Tabela tabela = null;
        for (String linha : texto.split("\\R")) {
            if (linha.isBlank()) {
                continue;
            }
            int igual = linha.indexOf('=');
            if (igual < 1) {
                erros.add("formato");
                continue;
            }
            String chave = linha.substring(0, igual);
            String valor = linha.substring(igual + 1);
            if (!vistos.add(chave)) {
                erros.add(chave);
                continue;
            }
            if ("versao".equals(chave)) {
                if (!"1".equals(valor) && !"2".equals(valor)) {
                    erros.add(chave);
                }
            } else if ("tabela".equals(chave)) {
                try {
                    tabela = valor.isEmpty() ? null : SMBShadowFotoTabela.abrir(valor);
                } catch (IOException erro) {
                    erros.add(chave);
                }
            } else if (chave.startsWith("curva_")) {
                SMBShadowFotoCurvas nova = curvas.com(chave.substring(6), valor);
                if (nova != null) {
                    curvas = nova;
                } else {
                    erros.add(chave);
                }
            } else {
                Ajuste ajuste = POR_ID.get(chave);
                try {
                    double numero = Double.parseDouble(valor);
                    if (aceita(ajuste, numero)) {
                        valores[ajuste.ordinal()] = (float) Math.clamp(numero, ajuste.minimo, ajuste.maximo);
                    } else {
                        erros.add(chave);
                    }
                } catch (NumberFormatException erro) {
                    erros.add(chave);
                }
            }
        }
        if (!vistos.contains("versao")) {
            erros.add("versao");
        }
        if (erros.isEmpty()) {
            cor = new Cor(valores, curvas, tabela);
            erroTabela = "";
        }
        return String.join(";", erros);
    }

    static void padrao() {
        cor = NEUTRA;
        erroTabela = "";
    }

    static String status() {
        return "ligada=" + ligada + ";comparacao=" + comparacao
                + ";ativo=" + aplica(ligada, comparacao == 1, cor) + ";curvas=" + cor.curvas().ativa()
                + ";hsl=" + cor.hslAtivo() + ";tabela=" + nomeTabela()
                + ";desenhados=" + desenhados + ";resultado=" + resultado;
    }
}
