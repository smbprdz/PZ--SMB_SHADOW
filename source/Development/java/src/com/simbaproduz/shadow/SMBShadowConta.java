package com.simbaproduz.shadow;

public final class SMBShadowConta {
    public static final double S = 0.023093667 / 16.0;
    public static final double ANDAR = 2.44949;
    public static final double ORIGEM_PROFUNDIDADE = 180.0;
    public static final double ALTURA_CAMERA = 0.72;

    private SMBShadowConta() {
    }

    public static double profundidade(double x, double y, double z, int cwx, int cwy) {
        return S * (ORIGEM_PROFUNDIDADE + 8.0 * (cwx + cwy) - x - y - 2.0 * z);
    }

    public static double telaX(double x, double y, double offX, double zoom) {
        return (64.0 * (x - y) - offX) / zoom;
    }

    public static double telaY(double x, double y, double z, double offY, double zoom) {
        return (32.0 * (x + y) - 192.0 * z - offY) / zoom;
    }

    public static void inverter(double telaX, double telaY, double zoom, double offX, double offY,
            double prof, int cwx, int cwy, double[] saida) {
        double d1 = (telaX * zoom + offX) / 64.0;
        double d2 = (telaY * zoom + offY) / 32.0;
        double q = ORIGEM_PROFUNDIDADE + 8.0 * (cwx + cwy) - prof / S;
        double z = (q - d2) / 8.0;
        double a = q - 2.0 * z;
        saida[0] = (a + d1) * 0.5;
        saida[1] = (a - d1) * 0.5;
        saida[2] = z;
    }

    public static void celulaParaMundo(int x, int y, int z, double px, double py, double d, double[] saida) {
        double zz = z + (1.0 - d) * 0.5 - (py - 192.0) / 256.0;
        double a = (x + y + 2.0 * z) + 4.0 * (1.0 - d) - 2.0 * zz;
        double dif = (x - y) + (px - 64.0) / 64.0;
        saida[0] = (a + dif) * 0.5;
        saida[1] = (a - dif) * 0.5;
        saida[2] = zz;
    }

    public static double celulaX(double x, double y, int qx, int qy) {
        return 64.0 + 64.0 * ((x - qx) - (y - qy));
    }

    public static double celulaY(double x, double y, double z, int qx, int qy, int qz) {
        return 192.0 + 32.0 * ((x - qx) + (y - qy)) - 192.0 * (z - qz);
    }

    public static double mapaU(double x, double y, double z, double sombraLeste, double sombraSul) {
        return (x - y) + z * (sombraLeste - sombraSul);
    }

    public static double mapaV(double x, double y, double z, double sombraLeste, double sombraSul) {
        return (x + y) + z * (sombraLeste + sombraSul);
    }

    public static double suave(double de, double ate, double x) {
        double t = Math.max(0.0, Math.min(1.0, (x - de) / (ate - de)));
        return t * t * (3.0 - 2.0 * t);
    }

    public static double encaixar(double valor, double passo) {
        return Math.floor(valor / passo) * passo;
    }
}
