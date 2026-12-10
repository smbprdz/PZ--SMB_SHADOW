package com.simbaproduz.shadow;

import java.util.Arrays;

final class SMBShadowFotoCurvas {
    static final int AMOSTRAS = 513;
    static final String CANAIS = "mrgb";
    private static final Curva IDENTIDADE = new Curva(new double[] {0, 1}, new double[] {0, 1});
    static final SMBShadowFotoCurvas NEUTRA = new SMBShadowFotoCurvas(
            new Curva[] {IDENTIDADE, IDENTIDADE, IDENTIDADE, IDENTIDADE});

    private final Curva[] curvas;
    private final float[] tabela;
    private final boolean ativa;

    private SMBShadowFotoCurvas(Curva[] curvas) {
        this.curvas = curvas;
        ativa = Arrays.stream(curvas).anyMatch(c -> !c.identidade());
        tabela = ativa ? criarTabela(curvas) : null;
    }

    SMBShadowFotoCurvas com(String canal, String pontos) {
        int indice = indice(canal);
        if (indice < 0) {
            return null;
        }
        Curva definida = pontos.isEmpty() ? IDENTIDADE : Curva.ler(pontos);
        if (definida == null) {
            return null;
        }
        Curva[] copia = curvas.clone();
        copia[indice] = definida;
        return new SMBShadowFotoCurvas(copia);
    }

    String ler(String canal) {
        int i = indice(canal);
        return i < 0 ? "" : curvas[i].texto();
    }

    String amostras(String canal) {
        int indice = indice(canal);
        if (indice < 0) {
            return "";
        }
        var texto = new StringBuilder();
        for (int i = 0; i <= 64; i++) {
            if (i != 0) {
                texto.append(';');
            }
            texto.append(curvas[indice].em(i / 64.0));
        }
        return texto.toString();
    }

    boolean ativa() {
        return ativa;
    }

    float[] tabela() {
        return tabela;
    }

    private static int indice(String canal) {
        return canal != null && canal.length() == 1 ? CANAIS.indexOf(canal.charAt(0)) : -1;
    }

    private static float[] criarTabela(Curva[] curvas) {
        float[] dados = new float[AMOSTRAS * 4];
        for (int i = 0; i < AMOSTRAS; i++) {
            double x = (double) i / (AMOSTRAS - 1);
            for (int c = 0; c < curvas.length; c++) {
                dados[i * 4 + c] = (float) curvas[c].em(x);
            }
        }
        return dados;
    }

    private static final class Curva {
        private final double[] x;
        private final double[] y;
        private final double[] inclina;
        private final boolean identidade;
        private final String texto;

        private Curva(double[] x, double[] y) {
            this.x = x;
            this.y = y;
            identidade = Arrays.equals(x, y);
            inclina = inclinacoes(x, y);
            var gravar = new StringBuilder();
            for (int i = 0; i < x.length; i++) {
                if (i != 0) {
                    gravar.append(';');
                }
                gravar.append(x[i]).append(',').append(y[i]);
            }
            texto = gravar.toString();
        }

        static Curva ler(String pontos) {
            if (pontos.length() > 512) {
                return null;
            }
            String[] pares = pontos.split(";", -1);
            if (pares.length < 2 || pares.length > 8) {
                return null;
            }
            double[] x = new double[pares.length];
            double[] y = new double[pares.length];
            try {
                for (int i = 0; i < pares.length; i++) {
                    String[] par = pares[i].split(",", -1);
                    if (par.length != 2) {
                        return null;
                    }
                    x[i] = Double.parseDouble(par[0]);
                    y[i] = Double.parseDouble(par[1]);
                    if (!Double.isFinite(x[i]) || !Double.isFinite(y[i]) || x[i] < 0 || x[i] > 1
                            || y[i] < 0 || y[i] > 1 || (i > 0 && x[i] - x[i - 1] < 0.0001)) {
                        return null;
                    }
                }
            } catch (NumberFormatException erro) {
                return null;
            }
            return x[0] == 0 && x[x.length - 1] == 1 ? new Curva(x, y) : null;
        }

        boolean identidade() {
            return identidade;
        }

        String texto() {
            return texto;
        }

        double em(double valor) {
            int i = 0;
            while (i < x.length - 2 && valor > x[i + 1]) {
                i++;
            }
            double largura = x[i + 1] - x[i];
            double t = (valor - x[i]) / largura;
            double t2 = t * t;
            double t3 = t2 * t;
            double resultado = (2 * t3 - 3 * t2 + 1) * y[i] + (t3 - 2 * t2 + t) * largura * inclina[i]
                    + (-2 * t3 + 3 * t2) * y[i + 1] + (t3 - t2) * largura * inclina[i + 1];
            return Math.clamp(resultado, Math.min(y[i], y[i + 1]), Math.max(y[i], y[i + 1]));
        }

        private static double[] inclinacoes(double[] x, double[] y) {
            double[] delta = new double[x.length - 1];
            double[] h = new double[delta.length];
            for (int i = 0; i < delta.length; i++) {
                h[i] = x[i + 1] - x[i];
                delta[i] = (y[i + 1] - y[i]) / h[i];
            }
            double[] m = new double[x.length];
            m[0] = delta[0];
            m[m.length - 1] = delta[delta.length - 1];
            for (int i = 1; i < m.length - 1; i++) {
                double a = delta[i - 1];
                double b = delta[i];
                if (a * b > 0) {
                    double pesoA = 2 * h[i] + h[i - 1];
                    double pesoB = h[i] + 2 * h[i - 1];
                    m[i] = (pesoA + pesoB) / (pesoA / a + pesoB / b);
                }
            }
            return m;
        }
    }
}
