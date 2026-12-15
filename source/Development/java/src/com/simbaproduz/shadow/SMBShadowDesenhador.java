package com.simbaproduz.shadow;

import java.util.concurrent.atomic.AtomicBoolean;
import zombie.core.SpriteRenderer;
import zombie.core.textures.TextureDraw;

final class SMBShadowDesenhador extends TextureDraw.GenericDrawer {
    private static final int TAMANHO_POOL = 8;
    private static final SMBShadowDesenhador[] POOL = new SMBShadowDesenhador[TAMANHO_POOL];
    private static volatile boolean limparPendente;

    static {
        for (int i = 0; i < TAMANHO_POOL; i++) {
            POOL[i] = new SMBShadowDesenhador(true);
        }
    }

    final SMBShadowRetrato retrato = new SMBShadowRetrato();
    private final AtomicBoolean ocupado = new AtomicBoolean();
    private final boolean doPool;

    private SMBShadowDesenhador(boolean doPool) {
        this.doPool = doPool;
    }

    static SMBShadowDesenhador obter() {
        for (SMBShadowDesenhador d : POOL) {
            if (d.ocupado.compareAndSet(false, true)) {
                return d;
            }
        }
        SMBShadowMedidor.alocouPool();
        SMBShadowDesenhador d = new SMBShadowDesenhador(false);
        d.ocupado.set(true);
        return d;
    }

    static void pedirLimpeza() {
        limparPendente = true;
        SpriteRenderer.instance.drawGeneric(new TextureDraw.GenericDrawer() {
            @Override
            public void render() {
                limparNaThreadDeDesenho();
            }
        });
    }

    static void limparNaThreadDeDesenho() {
        if (!limparPendente) {
            return;
        }
        limparPendente = false;
        try {
            SMBShadowGL.instancia().liberar();
        } catch (RuntimeException | LinkageError erro) {
            System.out.println("[SMB SHADOW] limpeza falhou: " + erro.getClass().getSimpleName());
        }
    }

    @Override
    public void render() {
        SMBShadowRetrato r = retrato;
        if (!SMBShadowEstado.ligado() || r.geracao != SMBShadowEstado.geracao()) {
            if (!SMBShadowEstado.ligado()) {
                limparPendente = true;
                limparNaThreadDeDesenho();
            }
            if (r.nRegistros > 0) {
                SMBShadowLuzes.reenviar();
            }
            return;
        }
        if (SpriteRenderer.instance.getRenderingPlayerIndex() != r.jogador) {
            SMBShadowEstado.recusar("jogador_da_vista_diferente");
            if (r.nRegistros > 0) {
                SMBShadowLuzes.reenviar();
            }
            return;
        }
        boolean medir = SMBShadowMedidor.ligado();
        long inicio = medir ? System.nanoTime() : 0L;
        try {
            String resultado = SMBShadowEstado.recusaTeste() ? "teste_forcado" : SMBShadowGL.instancia().desenhar(r);
            if ("desenhado".equals(resultado) || "sem_luz".equals(resultado)) {
                SMBShadowEstado.desenhou();
            } else {
                SMBShadowEstado.recusar(resultado);
                if (r.nRegistros > 0) {
                    SMBShadowLuzes.reenviar();
                }
            }
        } catch (RuntimeException | LinkageError erro) {
            SMBShadowEstado.falhar("desenho", erro);
            limparPendente = true;
            limparNaThreadDeDesenho();
        } finally {
            if (medir) {
                SMBShadowMedidor.somar(SMBShadowMedidor.DESENHADOR, (System.nanoTime() - inicio) / 1000.0);
            }
        }
    }

    @Override
    public void postRender() {
        retrato.cena = null;
        retrato.estadoCorpos = null;
        if (doPool) {
            ocupado.set(false);
        }
    }
}
