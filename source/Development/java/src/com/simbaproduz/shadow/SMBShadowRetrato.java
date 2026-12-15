package com.simbaproduz.shadow;

final class SMBShadowRetrato {
    int geracao;
    int jogador;
    int modo;
    boolean medir;
    double zoom;
    double zoomRegiao;
    double offX;
    double offY;
    int cwx;
    int cwy;
    double tremorX;
    double tremorY;
    boolean corrigirTremor;
    int telaLargura;
    int telaAltura;
    float camX;
    float camY;
    float camZ;
    int nivelMin;
    int nivelMax;
    int luzAtiva;
    double sombraLeste;
    double sombraSul;
    double sombraLesteC;
    double sombraSulC;
    double forca;
    double intensidade;
    double forcaEmPe;
    int receber;
    double recuo;
    int resolucao;
    String fonteLuz = "";
    double[] referencias = new double[0];
    String[] rotulos = new String[0];
    SMBShadowCena cena;
    Object estadoCorpos;
    int corpoDe = -1;
    int corpoAte = -1;
    float[] pegadas = new float[SMBShadowGancho.PEGADA * 256];
    int nPegadas;
    boolean zumbisCompletos;
    boolean arvores = true;
    final float[] vento = new float[SMBShadowMundo.VENTOS];
    int nVento;
    boolean ehLua;
    boolean jogadorDentro;
    float ceuJogo = 1.0f;
    double escalaCeu = 1.0;
    double fonteForcaSol;
    boolean luzesArmadas;
    double pesoLuzes;
    int luzesSombra;
    float ambienteJogo;
    final float[] luzes = new float[SMBShadowLuzes.LUZ_FLOATS * SMBShadowLuzes.MAX_LUZES];
    int nLuzes;
    final int[] registros = new int[SMBShadowLuzes.REG_INTS * SMBShadowLuzes.MAX_REGISTROS];
    int nRegistros;
    boolean heliVisivel;
    float heliAlfa;
    float heliRotor;
    float heliX;
    float heliY;
    float heliNivel;
    float heliBorda;
    float heliCos;
    float heliSen;
    float heliForca;
    float heliEscalaLado = 1f;

    double origemX() {
        return cwx * 8.0;
    }

    double origemY() {
        return cwy * 8.0;
    }

    double offXRelativo() {
        return offX - 64.0 * (origemX() - origemY());
    }

    double offYRelativo() {
        return offY - 32.0 * (origemX() + origemY());
    }
}
