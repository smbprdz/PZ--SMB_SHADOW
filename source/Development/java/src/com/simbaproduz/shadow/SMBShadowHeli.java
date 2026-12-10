package com.simbaproduz.shadow;

import com.simbaproduz.shadow.helicoptero.AmostraHeli;
import com.simbaproduz.shadow.helicoptero.Contrato;
import com.simbaproduz.shadow.helicoptero.Interpolador;
import com.simbaproduz.shadow.helicoptero.LeitorSave;
import com.simbaproduz.shadow.helicoptero.MiraHeli;
import com.simbaproduz.shadow.helicoptero.RumoColado;
import com.simbaproduz.shadow.helicoptero.SelecaoFonte;
import com.simbaproduz.shadow.helicoptero.VooHelicoptero;
import java.lang.ref.WeakReference;
import java.util.Locale;
import zombie.GameTime;
import zombie.characters.IsoPlayer;
import zombie.iso.Helicopter;
import zombie.iso.IsoCell;
import zombie.iso.IsoWorld;
import zombie.vehicles.BaseVehicle;

final class SMBShadowHeli {
    static final int ID = 32767;
    private static final double VEICULO_COM_EVENTO_S = 1.0;
    private static final double VEICULO_SEM_EVENTO_S = 5.0;
    private static final float ALFA_MINIMO = 0.01f;
    private static final double INTERVALO_DIRETO_S = 0.035;
    private static final LeitorSave LEITOR = new LeitorSave();
    private static final AmostraHeli AMOSTRA = new AmostraHeli();
    private static final SelecaoFonte SELECAO = new SelecaoFonte();
    private static Interpolador interpolador = new Interpolador();
    private static final Interpolador.Saida SAIDA = new Interpolador.Saida();
    private static RumoColado colado = new RumoColado();
    private static MiraHeli mira = new MiraHeli();
    private static final VooHelicoptero.Saida VS = new VooHelicoptero.Saida();
    private static VooHelicoptero voo = new VooHelicoptero(VooHelicoptero.Modo.PROPRIO);
    private static double relogio;
    private static LeitorSave.Escritor escritor;
    private static Helicopter doEscritor;
    private static WeakReference<BaseVehicle> veiculo;
    private static double proximoVeiculo;
    private static boolean emUso;
    private static int ultimaGeracao = Integer.MIN_VALUE;
    private static volatile String recusa = "";
    private static volatile long leituras;
    private static volatile long quadrosVisiveis;
    private static volatile int fonte;
    private static volatile boolean ativoVisto;
    private static volatile float vx;
    private static volatile float vy;
    private static volatile float vAltura;
    private static volatile float vRumo;
    private static volatile float vAlfa;
    private static volatile float vVelocidade;
    private static volatile String veiculoNome = "";
    private static volatile float[] fixo;
    private static volatile boolean gravar;
    private static final StringBuilder GRAVADO = new StringBuilder();
    private static double gravadoEm;

    private SMBShadowHeli() {
    }

    static void fixar(String valor) {
        if (valor == null || valor.isBlank() || valor.equalsIgnoreCase("nao")) {
            fixo = null;
            return;
        }
        String[] partes = valor.split(",");
        if (partes.length != 3) {
            throw new IllegalArgumentException("helicopterofixo=x,y,rumo");
        }
        float x = Float.parseFloat(partes[0].trim());
        float y = Float.parseFloat(partes[1].trim());
        float rumo = Float.parseFloat(partes[2].trim());
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(rumo)) {
            throw new IllegalArgumentException("helicopterofixo fora da faixa");
        }
        fixo = new float[] {x, y, rumo};
    }

    static void gravar(boolean valor) {
        if (!valor) {
            descarregar();
        }
        gravar = valor;
    }

    private static void anotar(double agora, boolean ativo, float x, float y, float jx, float jy, int estado, VooHelicoptero.Saida s, double solX, double solY) {
        if (!gravar) {
            return;
        }
        GameTime gt = GameTime.getInstance();
        double nivel = SMBShadowEstado.helicopteroAltura() / Contrato.ANDAR_M;
        double ox = s.x + nivel * solX;
        double oy = s.y + nivel * solY;
        double dSom = ativo ? Math.hypot(x - jx, y - jy) : Double.NaN;
        double dHeli = s.visivel ? Math.hypot(s.x - jx, s.y - jy) : Double.NaN;
        double dSombra = s.visivel ? Math.hypot(ox - jx, oy - jy) : Double.NaN;
        GRAVADO.append(String.format(Locale.ROOT, "%.4f,%d,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.4f,%.3f,%.2f,%.4f,%d,%d,%.3f,%.3f,%.3f,%d,%.4f,%.3f,%.3f,%.3f,%.3f,%.3f,%c%n", agora,
                ativo ? 1 : 0, x, y, jx, jy, s.visivel ? s.x : Float.NaN, s.visivel ? s.y : Float.NaN, s.visivel ? s.rumo : Float.NaN,
                s.visivel ? s.alfa : 0f, s.velocidade, s.inclinacao, s.fase, s.manobra, s.centroX, s.centroY,
                gt == null ? Float.NaN : gt.getMultiplier(), estado, System.nanoTime() / 1.0e9, dSom, dHeli, dSombra, nivel * solX, nivel * solY, (char) ('A' + SMBShadowEstado.helicopteroMira())));
        if (agora - gravadoEm > 2.0 || GRAVADO.length() > 65536) {
            descarregar();
            gravadoEm = agora;
        }
    }

    private static void descarregar() {
        if (GRAVADO.length() == 0) {
            return;
        }
        try {
            java.nio.file.Path arquivo = java.nio.file.Path.of(zombie.ZomboidFileSystem.instance.getCacheDir(), "smb_shadow_heli_trajetoria.csv");
            boolean novo = !java.nio.file.Files.exists(arquivo);
            String cabecalho = novo ? "t,ativo,x_jogo,y_jogo,x_jogador,y_jogador,x_sombra,y_sombra,rumo,alfa,velocidade,inclinacao,fase,manobra,centroX,centroY,multiplicador,estado,t_real,d_som,d_heli,d_sombra,desloc_sol_x,desloc_sol_y,perfil\n" : "";
            java.nio.file.Files.writeString(arquivo, cabecalho + GRAVADO, java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException | RuntimeException e) {
            System.out.println("[SMB SHADOW] recusa: helicoptero_gravar " + e.getClass().getSimpleName());
            gravar = false;
        }
        GRAVADO.setLength(0);
    }

    static String texto() {
        String nome = switch (fonte) {
            case 1 -> "veiculo";
            case 2 -> "evento";
            case 3 -> "fixo";
            default -> "nenhuma";
        };
        return String.format(Locale.ROOT, "fonte=%s:ativo%b:x%.2f:y%.2f:altura%.1f:rumo%.3f:alfa%.3f:vel%.2f:intervalo%.3f:atraso%.3f:leituras%d:visiveis%d:veiculo%s:recusa%s",
                nome, ativoVisto, vx, vy, vAltura, vRumo, vAlfa, vVelocidade, interpolador.intervaloEstimado(), interpolador.atrasoAtual(),
                leituras, quadrosVisiveis, veiculoNome, recusa);
    }

    static void preencher(SMBShadowRetrato r, boolean sombra) {
        r.heliVisivel = false;
        r.heliAlfa = 0f;
        r.heliEscalaLado = 1f;
        if (r.jogador == 0) {
            GameTime gt = GameTime.getInstance();
            relogio += gt == null ? 0.0 : Math.max(0.0, gt.getTimeDelta());
        }
        if (!sombra || !SMBShadowEstado.helicoptero()) {
            soltar();
            return;
        }
        float[] f = fixo;
        if (f != null) {
            fonte = 3;
            desenhar(r, f[0], f[1], (float) SMBShadowEstado.helicopteroAltura(), f[2], 1f, 0f);
            return;
        }
        IsoWorld mundo = IsoWorld.instance;
        Helicopter h = mundo == null ? null : mundo.helicopter;
        boolean ativo = h != null && h.isActive();
        double agora = System.nanoTime() / 1.0e9;
        boolean varrer = agora >= proximoVeiculo;
        if (!ativo && !emUso && !varrer && veiculo == null) {
            return;
        }
        if (r.geracao != ultimaGeracao) {
            ultimaGeracao = r.geracao;
            interpolador = new Interpolador();
            voo = new VooHelicoptero(VooHelicoptero.Modo.PROPRIO);
            colado = new RumoColado();
            mira = new MiraHeli();
        }
        float x = 0f;
        float y = 0f;
        if (ativo) {
            if (h != doEscritor) {
                doEscritor = h;
                escritor = h::save;
            }
            LeitorSave.Resultado lido = LEITOR.capturar(escritor, AMOSTRA);
            leituras++;
            if (lido != LeitorSave.Resultado.OK) {
                if (!recusa.equals(lido.name())) {
                    recusa = lido.name();
                    System.out.println("[SMB SHADOW] recusa: helicoptero_" + recusa);
                }
                ativo = false;
            } else {
                ativo = AMOSTRA.ativo;
                x = AMOSTRA.x;
                y = AMOSTRA.y;
            }
        }
        ativoVisto = ativo;
        BaseVehicle v = veiculoDoEvento(ativo, x, y, varrer);
        if (varrer) {
            proximoVeiculo = agora + (ativo ? VEICULO_COM_EVENTO_S : VEICULO_SEM_EVENTO_S);
        }
        SelecaoFonte.Fonte escolhida = SELECAO.escolher(agora, v != null, ativo);
        if (escolhida == SelecaoFonte.Fonte.VEICULO) {
            fonte = 1;
            interpolador.alimentar(agora, false, 0f, 0f, Float.NaN);
            emUso = false;
            if (v != null) {
                veiculoNome = v.getScriptName();
                vx = v.getX();
                vy = v.getY();
                vAltura = v.getZ() * Contrato.ANDAR_M;
            }
            vAlfa = 0f;
            return;
        }
        fonte = escolhida == SelecaoFonte.Fonte.EVENTO ? 2 : 0;
        IsoPlayer jogador = IsoPlayer.getInstance();
        float jx = jogador == null ? Float.NaN : jogador.getX();
        float jy = jogador == null ? Float.NaN : jogador.getY();
        VooHelicoptero.Saida s = VS;
        boolean evento = escolhida == SelecaoFonte.Fonte.EVENTO;
        if (r.jogador == 0) {
            if (SMBShadowEstado.helicopteroVooProprio()) {
                voo.atualizar(relogio, evento, x, y, jx, jy, s);
            } else {
                interpolador.alimentar(agora, evento, x, y, (float) SMBShadowEstado.helicopteroAltura());
                interpolador.avaliar(agora, SAIDA);
                boolean modoMira = SMBShadowEstado.helicopteroVoo() == 0;
                if (evento) {
                    if (modoMira) {
                        if (mira.perfil() != SMBShadowEstado.helicopteroMira()) {
                            mira.perfil(SMBShadowEstado.helicopteroMira());
                        }
                        mira.alimentar(agora, x, y, jx, jy);
                    } else {
                        colado.alimentar(agora, x, y);
                    }
                } else {
                    colado.reiniciar();
                    if (!SAIDA.visivel || SAIDA.alfa <= 0f) {
                        mira.reiniciar();
                    }
                }
                boolean direto = evento && interpolador.intervaloEstimado() <= INTERVALO_DIRETO_S;
                s.visivel = SAIDA.visivel;
                if (modoMira && mira.iniciado()) {
                    s.x = (float) mira.x();
                    s.y = (float) mira.y();
                    s.rumo = (float) mira.rumo();
                } else {
                    s.x = direto ? x : SAIDA.x;
                    s.y = direto ? y : SAIDA.y;
                    s.rumo = (float) (colado.valido() ? colado.rumo() : SAIDA.rumo);
                }
                s.alfa = SAIDA.alfa;
                s.velocidade = SAIDA.velocidade;
                s.inclinacao = 0f;
                s.arfagem = 0f;
                s.fase = -1;
                s.manobra = -1;
                s.centroX = Float.NaN;
                s.centroY = Float.NaN;
            }
            anotar(SMBShadowEstado.helicopteroVooProprio() ? relogio : agora, ativo, x, y, jx, jy, ativo ? AMOSTRA.estado : -1, s, r.sombraLeste, r.sombraSul);
        }
        emUso = s.visivel && s.alfa > 0f;
        vAlfa = emUso ? s.alfa : 0f;
        if (!emUso || s.alfa < ALFA_MINIMO) {
            return;
        }
        desenhar(r, s.x, s.y, (float) SMBShadowEstado.helicopteroAltura(), s.rumo, s.alfa, s.velocidade);
        r.heliEscalaLado = (float) Math.max(0.5, Math.cos(s.inclinacao));
    }

    static float borda(float altura) {
        return (float) (SMBShadowEstado.helicopteroBorda() * altura / Contrato.ALTURA_PADRAO_M);
    }

    private static void desenhar(SMBShadowRetrato r, float x, float y, float altura, float rumo, float alfa, float velocidade) {
        r.heliX = (float) (x - r.origemX());
        r.heliY = (float) (y - r.origemY());
        r.heliNivel = altura / Contrato.ANDAR_M;
        r.heliBorda = borda(altura);
        r.heliCos = (float) Math.cos(rumo);
        r.heliSen = (float) Math.sin(rumo);
        r.heliForca = (float) SMBShadowEstado.helicopteroForca();
        r.heliVisivel = true;
        r.heliAlfa = alfa;
        r.heliRotor = (float) SMBShadowEstado.helicopteroRotor();
        quadrosVisiveis++;
        vx = x;
        vy = y;
        vAltura = altura;
        vRumo = rumo;
        vAlfa = alfa;
        vVelocidade = velocidade;
    }

    private static void soltar() {
        if (emUso) {
            interpolador = new Interpolador();
            emUso = false;
        }
        vAlfa = 0f;
    }

    private static BaseVehicle veiculoDoEvento(boolean eventoAtivo, float ex, float ey, boolean varrer) {
        BaseVehicle guardado = veiculo == null ? null : veiculo.get();
        if (guardado != null && guardado.isExistInTheWorld()) {
            float d = (float) Math.hypot(guardado.getX() - ex, guardado.getY() - ey);
            if (SelecaoFonte.veiculoEhHelicoptero(guardado.getScriptName(), guardado.getZ() * Contrato.ANDAR_M, d, eventoAtivo)) {
                return guardado;
            }
        }
        veiculo = null;
        if (!varrer) {
            return null;
        }
        IsoCell celula = IsoWorld.instance == null ? null : IsoWorld.instance.getCell();
        if (celula == null) {
            return null;
        }
        for (BaseVehicle b : celula.getVehicles()) {
            if (b == null) {
                continue;
            }
            float d = (float) Math.hypot(b.getX() - ex, b.getY() - ey);
            if (SelecaoFonte.veiculoEhHelicoptero(b.getScriptName(), b.getZ() * Contrato.ANDAR_M, d, eventoAtivo)) {
                veiculo = new WeakReference<>(b);
                return b;
            }
        }
        return null;
    }
}
