package com.simbaproduz.shadow;

import com.simbaproduz.shadow.ceu.EntradaCeu;
import com.simbaproduz.shadow.ceu.SMBShadowCeu;
import com.simbaproduz.shadow.ceu.SaidaCeu;
import zombie.GameTime;
import zombie.SandboxOptions;
import zombie.core.opengl.RenderSettings;
import zombie.erosion.season.ErosionSeason;
import zombie.iso.weather.ClimateManager;
import zombie.iso.weather.ClimateMoon;

final class SMBShadowLuz {
    private static final EntradaCeu ENTRADA = new EntradaCeu();
    private static final SaidaCeu SAIDA = new SaidaCeu();
    private static volatile double[] fixa;
    private static volatile String ultima = "";
    private static volatile double ultimaHora;
    private static volatile double ultimaElev;
    private static volatile double ultimaAzim;
    private static volatile double ultimoLeste;
    private static volatile double ultimoSul;
    private static volatile double ultimaForca;
    private static volatile double ultimaElevVerdadeira;
    private static volatile double ultimaElevContinua;
    private static volatile double ultimoMeioDia;
    private static volatile double ultimasHorasLuz;
    private static volatile int ultimaFase;
    private static volatile double ultimaParcela;
    private static volatile double ultimoBrilho;
    private static volatile double ultimoMoonFloat;
    private static volatile long ultimaLeituraMs;
    private static final double LUA_MAXIMA = 0.14;

    private SMBShadowLuz() {
    }

    static void fixar(String valor) {
        if (valor == null || valor.isBlank() || valor.equalsIgnoreCase("nao")) {
            fixa = null;
            return;
        }
        String[] partes = valor.split(",");
        if (partes.length != 3) {
            throw new IllegalArgumentException("luzfixa=leste,sul,forca");
        }
        double leste = Double.parseDouble(partes[0].trim());
        double sul = Double.parseDouble(partes[1].trim());
        double forca = Double.parseDouble(partes[2].trim());
        if (!Double.isFinite(leste) || !Double.isFinite(sul) || !Double.isFinite(forca)
                || Math.hypot(leste, sul) > 9.9 || forca < 0 || forca > 1) {
            throw new IllegalArgumentException("luzfixa fora da faixa");
        }
        fixa = new double[] {leste, sul, forca};
    }

    static String texto() {
        return String.format(java.util.Locale.ROOT, "fonte=%s:hora%.3f:meio%.3f:luzH%.3f:elev%.3f:azim%.3f:elevVerd%.3f:elevCont%.3f:leste%.4f:sul%.4f:forca%.3f:luaFase%d:luaBrilho%.3f:moonFloat%.2f:parcelaLua%.3f",
                ultima, ultimaHora, ultimoMeioDia, ultimasHorasLuz, ultimaElev, ultimaAzim, ultimaElevVerdadeira, ultimaElevContinua, ultimoLeste, ultimoSul, ultimaForca,
                ultimaFase, ultimoBrilho, ultimoMoonFloat, ultimaParcela);
    }

    private static double pisoNoite() {
        SandboxOptions o = SandboxOptions.instance;
        int v = o == null ? 3 : o.nightDarkness.getValue();
        return switch (v) {
            case 1 -> 0.0;
            case 2 -> 0.07;
            case 4 -> 0.25;
            default -> 0.15;
        };
    }

    private static double parcelaLua(int jogador, double moonFloat) {
        RenderSettings rs = RenderSettings.getInstance();
        RenderSettings.PlayerRenderSettings p = rs == null ? null : rs.getPlayerSettings(jogador);
        if (p == null) {
            return 0.0;
        }
        double ambiente = Math.max(0.02, p.getAmbient());
        double parte = 0.075 * moonFloat * Math.max(0.0, Math.min(1.0, p.getNight()));
        return Math.max(0.0, Math.min(1.0, parte / ambiente));
    }

    static long atualizadoEmMs() {
        return ultimaLeituraMs;
    }

    static void preencher(SMBShadowRetrato r) {
        ultimaLeituraMs = System.currentTimeMillis();
        double[] f = fixa;
        if (f != null) {
            r.sombraLeste = f[0];
            r.sombraSul = f[1];
            r.sombraLesteC = f[0];
            r.sombraSulC = f[1];
            r.forca = f[2];
            r.luzAtiva = f[2] > SMBShadowCeu.FORCA_MINIMA ? 1 : 0;
            r.fonteLuz = "fixa";
            r.ehLua = false;
            r.escalaCeu = 1.0;
            r.fonteForcaSol = f[2];
            return;
        }
        GameTime tempo = GameTime.getInstance();
        ClimateManager clima = ClimateManager.getInstance();
        if (tempo == null || clima == null) {
            r.luzAtiva = 0;
            r.forca = 0;
            r.fonteLuz = "sem_estado";
            r.ehLua = false;
            r.escalaCeu = 1.0;
            r.fonteForcaSol = 0.0;
            return;
        }
        EntradaCeu e = ENTRADA;
        e.ano = tempo.getYear();
        e.mes = tempo.getMonth();
        e.dia = tempo.getDayPlusOne();
        e.hora = tempo.getTimeOfDay();
        ClimateManager.DayInfo dia = clima.getCurrentDay();
        ErosionSeason estacao = dia == null ? null : dia.season;
        if (estacao != null) {
            e.latitude = estacao.getLat() == 0 ? 38.0 : estacao.getLat();
            e.meioDia = estacao.getDayHighNoon();
            e.horasLuz = estacao.getDaylight();
        } else {
            e.latitude = 38.0;
            e.meioDia = 12.5;
            e.horasLuz = 12.0;
        }
        boolean neve = clima.getPrecipitationIsSnow();
        float precipitacao = clima.getPrecipitationIntensity();
        e.neblina = clima.getFogIntensity();
        e.chuva = neve ? 0.0 : precipitacao;
        e.neve = neve ? precipitacao : 0.0;
        e.nuvem = clima.getCloudIntensity();
        ClimateMoon lua = ClimateMoon.getInstance();
        e.faseLuaJogo = -1;
        e.moonFloat = lua == null ? 0.0 : lua.getMoonFloat();
        e.modoRelogio = EntradaCeu.MODO_ASTRONOMICO;
        e.pisoLuzNoite = pisoNoite();
        SaidaCeu s = SAIDA;
        SMBShadowCeu.calcular(e, s, SMBShadowEstado.solEstavel());
        boolean sol = s.fonteDirecao == SaidaCeu.SOL;
        int ativa = s.luzAtiva;
        if (SMBShadowEstado.solLiso()) {
            double forcaSol = SMBShadowCrepusculo.forcaSol(s.solElevVerdadeira, s.solEncoberto);
            double elevQ = SMBShadowCrepusculo.elevacao(sol ? s.solLuzElevSemCorte : s.luaLuzElevSemCorte);
            double azimQ = sol ? s.solLuzAzim : s.luaLuzAzim;
            double elevC = SMBShadowCrepusculo.elevacao(sol ? s.solElevVerdadeira : s.luaElevVerdadeira);
            double azimC = sol ? s.solAzimVerdadeiro : s.luaAzimVerdadeiro;
            r.sombraLeste = SMBShadowCrepusculo.leste(elevQ, azimQ);
            r.sombraSul = SMBShadowCrepusculo.sul(elevQ, azimQ);
            r.sombraLesteC = SMBShadowCrepusculo.leste(elevC, azimC);
            r.sombraSulC = SMBShadowCrepusculo.sul(elevC, azimC);
            r.forca = sol ? forcaSol : s.luzForca;
            r.fonteForcaSol = sol ? forcaSol : 0.0;
            if (sol) {
                ativa = forcaSol > SMBShadowCeu.FORCA_MINIMA ? SaidaCeu.SOL : SaidaCeu.NENHUMA;
            }
            ultimaElev = elevQ;
            ultimaElevContinua = elevC;
        } else {
            r.sombraLeste = s.sombraLeste;
            r.sombraSul = s.sombraSul;
            r.sombraLesteC = s.sombraLeste;
            r.sombraSulC = s.sombraSul;
            r.forca = s.luzForca;
            r.fonteForcaSol = sol ? s.solForca : 0.0;
            ultimaElev = s.luzElev;
            ultimaElevContinua = s.luzElev;
        }
        r.ehLua = ativa == SaidaCeu.LUA;
        r.luzAtiva = ativa == SaidaCeu.NENHUMA || (r.ehLua && !SMBShadowEstado.lua()) ? 0 : 1;
        r.escalaCeu = r.ehLua ? parcelaLua(r.jogador, e.moonFloat) / LUA_MAXIMA : 1.0;
        r.fonteLuz = ativa == SaidaCeu.SOL ? "ceu_sol" : ativa == SaidaCeu.LUA ? "ceu_lua" : "ceu_nenhuma";
        ultimaFase = s.luaFase8;
        ultimaParcela = r.ehLua ? r.escalaCeu * LUA_MAXIMA : 0.0;
        ultimoBrilho = s.luaBrilho;
        ultimoMoonFloat = e.moonFloat;
        ultima = r.fonteLuz;
        ultimaHora = e.hora;
        ultimoMeioDia = e.meioDia;
        ultimasHorasLuz = e.horasLuz;
        ultimaAzim = s.luzAzim;
        ultimaElevVerdadeira = s.solElevVerdadeira;
        ultimoLeste = r.sombraLeste;
        ultimoSul = r.sombraSul;
        ultimaForca = r.forca;
    }
}
