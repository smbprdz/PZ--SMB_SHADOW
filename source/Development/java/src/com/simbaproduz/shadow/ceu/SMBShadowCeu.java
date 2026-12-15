package com.simbaproduz.shadow.ceu;

public final class SMBShadowCeu {
    public static final double ANDAR = 2.4494897427831781;
    public static final double FUSO_HORAS = 5.0;
    public static final double DEGRAU_GRAUS = 0.25;
    public static final double ELEVACAO_MINIMA_GRAUS = 14.0;
    public static final double PASSO_SOL_BAIXO_GRAUS = 0.05;
    public static final double ELEVACAO_PASSO_FINO = 20.0;
    public static final double ELEVACAO_PASSO_CHEIO = 45.0;
    private static final double SOL_LIMITE = -6.0;
    private static final double TOMADA_FIM = -12.0;
    private static final double SOL_PLENO = 12.0;
    public static final double FORCA_MINIMA = 0.02;
    private static final double LUA_MAXIMA = 0.14;
    private static final double SINODICO = 29.530588853;
    private static final double LUA_REF = 5.2597;
    private static final double LATITUDE_PADRAO = 38.0;
    private static final double R2D = 180.0 / Math.PI;
    private static final double D2R = Math.PI / 180.0;

    public static final SMBShadowCeu PADRAO = new SMBShadowCeu(FUSO_HORAS, DEGRAU_GRAUS, ELEVACAO_MINIMA_GRAUS);
    public static final SMBShadowCeu DEGRAU_FIXO = new SMBShadowCeu(FUSO_HORAS, DEGRAU_GRAUS, ELEVACAO_MINIMA_GRAUS, false);

    private final double fuso;
    private final double degrau;
    private final double minimo;
    private final boolean passoPorElevacao;

    public SMBShadowCeu(double fusoHoras, double degrauGraus, double elevacaoMinimaGraus) {
        this(fusoHoras, degrauGraus, elevacaoMinimaGraus, true);
    }

    public SMBShadowCeu(double fusoHoras, double degrauGraus, double elevacaoMinimaGraus, boolean passoPorElevacao) {
        this.fuso = fusoHoras;
        this.degrau = degrauGraus;
        this.minimo = elevacaoMinimaGraus;
        this.passoPorElevacao = passoPorElevacao;
    }

    public static void calcular(EntradaCeu e, SaidaCeu s) {
        PADRAO.executar(e, s);
    }

    public static void calcular(EntradaCeu e, SaidaCeu s, boolean passoPorElevacao) {
        (passoPorElevacao ? PADRAO : DEGRAU_FIXO).executar(e, s);
    }

    public void executar(EntradaCeu e, SaidaCeu s) {
        double latGraus = e.latitude == 0.0 ? LATITUDE_PADRAO : e.latitude;
        double lat = latGraus * D2R;
        double d = diasJ2000(e.ano, e.mes + 1, e.dia, e.hora, fuso);

        double g = (357.529 + 0.98560028 * d) * D2R;
        double lambda = (280.459 + 0.98564736 * d + 1.915 * Math.sin(g) + 0.02 * Math.sin(2.0 * g)) * D2R;
        double eps = (23.439 - 3.6e-7 * d) * D2R;
        double sinEps = Math.sin(eps);
        double cosEps = Math.cos(eps);
        double decSol = Math.asin(sinEps * Math.sin(lambda));
        double arSol = Math.atan2(cosEps * Math.sin(lambda), Math.cos(lambda));

        double ha = anguloHorario(e, lat, decSol);
        s.declinacaoSol = decSol * R2D;
        s.anguloHorario = ha * R2D;

        double elongacao;
        double brilho;
        if (e.modoRelogio == EntradaCeu.MODO_DIA_DO_JOGO && e.faseLuaJogo >= 0) {
            elongacao = 2.0 * Math.PI * e.faseLuaJogo / 8.0;
            brilho = e.moonFloat;
        } else {
            double idade = (d - LUA_REF) % SINODICO;
            if (idade < 0.0) {
                idade += SINODICO;
            }
            elongacao = 2.0 * Math.PI * idade / SINODICO;
            double a = Math.abs(180.0 - elongacao * R2D);
            brilho = Math.pow(10.0, -0.4 * (0.026 * a + 4.0e-9 * a * a * a * a));
        }
        double lambdaLua = lambda + elongacao;
        double decLua = Math.asin(sinEps * Math.sin(lambdaLua));
        double arLua = Math.atan2(cosEps * Math.sin(lambdaLua), Math.cos(lambdaLua));
        double haLua = ha - (arLua - arSol);

        double sinLat = Math.sin(lat);
        double cosLat = Math.cos(lat);

        s.solElevVerdadeira = elevacao(sinLat, cosLat, decSol, ha);
        s.solAzimVerdadeiro = azimute(cosLat, sinLat, decSol, ha);
        s.luaElevVerdadeira = elevacao(sinLat, cosLat, decLua, haLua);
        s.luaAzimVerdadeiro = azimute(cosLat, sinLat, decLua, haLua);

        double decSolCheio = quantizar(decSol);
        double passoSol = passoPorElevacao ? passoDoSol(elevacao(sinLat, cosLat, decSolCheio, quantizar(ha)) * R2D) : degrau;
        double decSolQ = passoSol >= degrau ? decSolCheio : quantizarFino(decSol, passoSol);
        double haQ = passoSol >= degrau ? quantizar(ha) : quantizarFino(ha, passoSol);
        double decLuaQ = quantizar(decLua);
        double haLuaQ = quantizar(haLua);
        double minRad = minimo * D2R;

        double elevSolQ = elevacao(sinLat, cosLat, decSolQ, haQ);
        double azSolQ = azimute(cosLat, sinLat, decSolQ, haQ);
        double elevLuaQ = elevacao(sinLat, cosLat, decLuaQ, haLuaQ);
        double azLuaQ = azimute(cosLat, sinLat, decLuaQ, haLuaQ);
        s.solLuzElev = Math.max(elevSolQ, minRad) * R2D;
        s.solLuzElevSemCorte = elevSolQ * R2D;
        s.solLuzAzim = azSolQ * R2D;
        s.luaLuzElev = Math.max(elevLuaQ, minRad) * R2D;
        s.luaLuzElevSemCorte = elevLuaQ * R2D;
        s.luaLuzAzim = azLuaQ * R2D;

        double encoberto = Math.max(e.neblina, Math.max(e.chuva, e.neve));
        double nuv = (e.nuvem - 0.22) / 0.78;
        nuv = nuv < 0.0 ? 0.0 : (nuv > 1.0 ? 1.0 : nuv);
        encoberto = Math.max(encoberto, 0.8 * nuv);

        double solElevGraus = s.solElevVerdadeira * R2D;
        s.solEncoberto = 1.0 - 0.85 * encoberto;
        s.solForca = passo(0.0, SOL_PLENO, solElevGraus) * s.solEncoberto;

        double luaElevGraus = s.luaElevVerdadeira * R2D;
        double luaCeu = brilho * passo(-1.0, 6.0, luaElevGraus);
        double tomada = passo(SOL_LIMITE, TOMADA_FIM, solElevGraus);
        double luzNoite = (e.pisoLuzNoite + 0.075 * e.moonFloat) / (0.15 + 0.075 * e.moonFloat);
        luzNoite = luzNoite < 0.0 ? 0.0 : (luzNoite > 1.0 ? 1.0 : luzNoite);
        s.luaBrilho = brilho;
        s.luaTomada = tomada;
        s.luaForca = LUA_MAXIMA * luaCeu * (1.0 - 0.9 * encoberto) * luzNoite * tomada;
        s.luaFase8 = (int) ((Math.round(elongacao / (2.0 * Math.PI) * 8.0) % 8L + 4L) % 8L);

        s.solElevVerdadeira = solElevGraus;
        s.solAzimVerdadeiro = s.solAzimVerdadeiro * R2D;
        s.luaElevVerdadeira = luaElevGraus;
        s.luaAzimVerdadeiro = s.luaAzimVerdadeiro * R2D;

        double tgSol = Math.tan(s.solLuzElev * D2R);
        s.solSombraLeste = -ANDAR * Math.sin(s.solLuzAzim * D2R) / tgSol;
        s.solSombraSul = ANDAR * Math.cos(s.solLuzAzim * D2R) / tgSol;
        s.solSombraComprimento = Math.hypot(s.solSombraLeste, s.solSombraSul);
        double tgLua = Math.tan(s.luaLuzElev * D2R);
        s.luaSombraLeste = -ANDAR * Math.sin(s.luaLuzAzim * D2R) / tgLua;
        s.luaSombraSul = ANDAR * Math.cos(s.luaLuzAzim * D2R) / tgLua;
        s.luaSombraComprimento = Math.hypot(s.luaSombraLeste, s.luaSombraSul);

        boolean sol = solElevGraus > SOL_LIMITE;
        s.fonteDirecao = sol ? SaidaCeu.SOL : SaidaCeu.LUA;
        double forca = sol ? s.solForca : s.luaForca;
        s.luzAtiva = forca > FORCA_MINIMA ? s.fonteDirecao : SaidaCeu.NENHUMA;
        s.luzForca = forca;
        double elev = sol ? s.solLuzElev : s.luaLuzElev;
        double azim = sol ? s.solLuzAzim : s.luaLuzAzim;
        s.luzElev = elev;
        s.luzAzim = azim;
        double ce = Math.cos(elev * D2R);
        s.luzX = Math.sin(azim * D2R) * ce;
        s.luzY = -Math.cos(azim * D2R) * ce;
        s.luzZ = Math.sin(elev * D2R);
        s.sombraLeste = sol ? s.solSombraLeste : s.luaSombraLeste;
        s.sombraSul = sol ? s.solSombraSul : s.luaSombraSul;
        s.sombraComprimento = sol ? s.solSombraComprimento : s.luaSombraComprimento;
        if (sol) {
            s.luzR = 1.0;
            s.luzG = 0.96;
            s.luzB = 0.88;
        } else {
            s.luzR = 0.62;
            s.luzG = 0.74;
            s.luzB = 1.0;
        }
    }

    private double anguloHorario(EntradaCeu e, double lat, double dec) {
        if (e.horasLuz >= 24.0) {
            return 0.0;
        }
        if (e.horasLuz <= 0.0) {
            return Math.PI;
        }
        double t = e.hora - e.meioDia;
        t -= 24.0 * Math.floor((t + 12.0) / 24.0);
        if (e.modoRelogio != EntradaCeu.MODO_DIA_DO_JOGO) {
            return t * 15.0 * D2R;
        }
        double x = -Math.tan(lat) * Math.tan(dec);
        x = x < -1.0 ? -1.0 : (x > 1.0 ? 1.0 : x);
        double semiarco = Math.acos(x);
        double d = e.horasLuz;
        double tPor = d / 2.0 + (24.0 - d) / 6.0;
        double at = Math.abs(t);
        double h;
        if (at <= tPor) {
            h = semiarco * at / tPor;
        } else {
            h = semiarco + (Math.PI - semiarco) * (at - tPor) / (12.0 - tPor);
        }
        return t < 0.0 ? -h : h;
    }

    private double quantizar(double rad) {
        double g = rad * R2D;
        return Math.rint(g / degrau) * degrau * D2R;
    }

    private static double quantizarFino(double rad, double passoGraus) {
        return Math.rint(rad * R2D / passoGraus) * passoGraus * D2R;
    }

    public double passoDoSol(double elevGraus) {
        double s = Math.sin(elevGraus * D2R);
        double fino = Math.sin(ELEVACAO_PASSO_FINO * D2R);
        double cheio = Math.sin(ELEVACAO_PASSO_CHEIO * D2R);
        double t = (s * s - fino * fino) / (cheio * cheio - fino * fino);
        t = t < 0.0 ? 0.0 : (t > 1.0 ? 1.0 : t);
        t = t * t * (3.0 - 2.0 * t);
        double alvo = PASSO_SOL_BAIXO_GRAUS + (degrau - PASSO_SOL_BAIXO_GRAUS) * t;
        double passo = degrau;
        while (passo > alvo && passo > degrau / 8.0) {
            passo *= 0.5;
        }
        return passo;
    }

    private static double elevacao(double sinLat, double cosLat, double dec, double h) {
        double s = sinLat * Math.sin(dec) + cosLat * Math.cos(dec) * Math.cos(h);
        return Math.asin(s < -1.0 ? -1.0 : (s > 1.0 ? 1.0 : s));
    }

    private static double azimute(double cosLat, double sinLat, double dec, double h) {
        double leste = -Math.cos(dec) * Math.sin(h);
        double norte = cosLat * Math.sin(dec) - sinLat * Math.cos(dec) * Math.cos(h);
        double a = Math.atan2(leste, norte);
        return a < 0.0 ? a + 2.0 * Math.PI : a;
    }

    private static double passo(double a, double b, double x) {
        double t = (x - a) / (b - a);
        t = t < 0.0 ? 0.0 : (t > 1.0 ? 1.0 : t);
        return t * t * (3.0 - 2.0 * t);
    }

    private static double diasJ2000(int ano, int mes, int dia, double hora, double fuso) {
        return diaCivil(ano, mes, dia) - diaCivil(2000, 1, 1) + (hora + fuso - 12.0) / 24.0;
    }

    private static long diaCivil(int ano, int mes, int dia) {
        int a = mes <= 2 ? ano - 1 : ano;
        long era = Math.floorDiv(a, 400);
        long yoe = a - era * 400;
        long doy = (153L * (mes + (mes > 2 ? -3 : 9)) + 2L) / 5L + dia - 1L;
        long doe = yoe * 365L + yoe / 4L - yoe / 100L + doy;
        return era * 146097L + doe - 719468L;
    }
}
