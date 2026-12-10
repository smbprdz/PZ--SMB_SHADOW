package com.simbaproduz.shadow;

import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.GameTime;
import zombie.characters.CharacterStat;
import zombie.characters.IsoPlayer;
import zombie.core.Core;
import zombie.iso.IsoCamera;
import zombie.iso.PlayerCamera;

public final class SMBShadowCamera {
    private static final Movimento[] MOVIMENTOS = {
        new Movimento(), new Movimento(), new Movimento(), new Movimento()
    };
    private static final double TAU = Math.PI * 2;
    private static final double TAXA_REPOUSO = 0.24;
    private static final double TAXA_CANSACO = 0.23;
    private static boolean ligada;
    private static double intensidade;
    private static double seguimento;

    public SMBShadowCamera() {
    }

    @LuaMethod(name = "smbShadowCameraRegular", global = true)
    public boolean smbShadowCameraRegular(boolean habilitada, double forca) {
        if (!Double.isFinite(forca) || forca < 0 || forca > 1) {
            return false;
        }
        ligada = habilitada && forca > 0;
        intensidade = forca;
        limparSeDesligada();
        return true;
    }

    @LuaMethod(name = "smbShadowCameraSeguimento", global = true)
    public boolean smbShadowCameraSeguimento(boolean habilitado, double forca) {
        if (!Double.isFinite(forca) || forca < 0 || forca > 1) {
            return false;
        }
        seguimento = habilitado ? forca : 0;
        limparSeDesligada();
        return true;
    }

    private static void limparSeDesligada() {
        if (!ligada && seguimento == 0) {
            for (Movimento movimento : MOVIMENTOS) {
                movimento.limpar();
            }
        }
    }

    @LuaMethod(name = "smbShadowCameraEstado", global = true)
    public String smbShadowCameraEstado(double indice) {
        if (indice != Math.rint(indice) || indice < 0 || indice >= MOVIMENTOS.length) {
            return "";
        }
        Movimento m = MOVIMENTOS[(int) indice];
        return "ligada=" + ligada + ";x=" + m.x + ";y=" + m.y + ";amplitude=" + m.amplitude
                + ";seguimento=" + seguimento + ";atrasoX=" + m.atraso.x + ";atrasoY=" + m.atraso.y;
    }

    public static void smbAntesDeCentralizar(PlayerCamera camera) {
        if (!ligada && seguimento == 0) {
            return;
        }
        int indice = camera.playerIndex;
        if (indice < 0 || indice >= MOVIMENTOS.length || IsoCamera.cameras[indice] != camera) {
            return;
        }
        Movimento m = MOVIMENTOS[indice];
        if (!(IsoCamera.getCameraCharacter() instanceof IsoPlayer jogador) || IsoPlayer.players[indice] != jogador
                || jogador.isDead()) {
            m.limpar();
            return;
        }
        m.deslocar(camera, jogador, System.nanoTime());
    }

    static final class Seguimento {
        double x;
        double y;

        void atualizar(double dx, double dy, double dz, double dt, double forca, double zoom, boolean interacao) {
            if (dx * dx + dy * dy > 2.25 || Math.abs(dz) > 0.75) {
                x = 0;
                y = 0;
                return;
            }
            double periodo = interacao || forca == 0 ? 0.06 : 0.09 + 0.24 * forca;
            double passo = -Math.expm1(-dt / periodo);
            double pesoMovimento = interacao || forca == 0 || dt <= 0 ? 0 : periodo * passo / dt;
            x = x * (1 - passo) - dx * pesoMovimento;
            y = y * (1 - passo) - dy * pesoMovimento;
            double limite = (6 + 20 * forca) * zoom;
            double pixels = Math.hypot((x - y) * 64, (x + y) * 32);
            if (pixels > limite) {
                x *= limite / pixels;
                y *= limite / pixels;
            }
            if (Math.abs(x) + Math.abs(y) < 0.00001) {
                x = 0;
                y = 0;
            }
        }
    }

    private static final class Movimento {
        private final Seguimento atraso = new Seguimento();
        private IsoPlayer jogador;
        private PlayerCamera camera;
        private long anterior;
        private double fase;
        private double amplitude;
        private float x;
        private float y;
        private float baseX;
        private float baseY;
        private float aplicadoX;
        private float aplicadoY;
        private float personagemX;
        private float personagemY;
        private float personagemZ;

        void limpar() {
            if (camera != null) {
                if (camera.deferedX == aplicadoX) {
                    camera.deferedX = baseX;
                }
                if (camera.deferedY == aplicadoY) {
                    camera.deferedY = baseY;
                }
            }
            camera = null;
            jogador = null;
            anterior = 0;
            fase = 0;
            amplitude = 0;
            x = 0;
            y = 0;
            atraso.x = 0;
            atraso.y = 0;
        }

        void deslocar(PlayerCamera atual, IsoPlayer alvo, long tempo) {
            if (jogador != alvo || camera != atual) {
                limpar();
                jogador = alvo;
                camera = atual;
                baseX = aplicadoX = camera.deferedX;
                baseY = aplicadoY = camera.deferedY;
                personagemX = alvo.getX();
                personagemY = alvo.getY();
                personagemZ = alvo.getZ();
                anterior = tempo;
                return;
            }
            double dt = Math.clamp((tempo - anterior) * 1e-9, 0, 0.05);
            anterior = tempo;
            if (GameTime.isGamePaused()) {
                return;
            }
            double folego = alvo.getStats().get(CharacterStat.ENDURANCE);
            double cansaco = Double.isFinite(folego) ? 1.0 - Math.clamp(folego, 0, 1) : 0;
            boolean interacao = alvo.getVehicle() != null || alvo.isAiming();
            double desejada = interacao || !ligada ? 0 : intensidade * (0.55 + 1.25 * cansaco);
            amplitude += (desejada - amplitude) * -Math.expm1(-dt / (interacao ? 0.12 : 0.48));
            fase = (fase + TAU * (TAXA_REPOUSO + TAXA_CANSACO * cansaco) * dt) % TAU;
            float zoom = Math.max(0.25f, Core.getInstance().getZoom(camera.playerIndex));
            float px = alvo.getX();
            float py = alvo.getY();
            float pz = alvo.getZ();
            atraso.atualizar(px - personagemX, py - personagemY, pz - personagemZ, dt, seguimento, zoom, interacao);
            personagemX = px;
            personagemY = py;
            personagemZ = pz;
            double horizontal = Math.sin(fase) * amplitude * zoom * 0.65;
            double vertical = -Math.cos(fase) * amplitude * zoom;
            x = (float) (atraso.x + vertical / 64.0 + horizontal / 128.0);
            y = (float) (atraso.y + vertical / 64.0 - horizontal / 128.0);
            if (camera.deferedX != aplicadoX) {
                baseX = camera.deferedX;
            }
            if (camera.deferedY != aplicadoY) {
                baseY = camera.deferedY;
            }
            camera.deferedX = aplicadoX = baseX + x;
            camera.deferedY = aplicadoY = baseY + y;
        }
    }
}
