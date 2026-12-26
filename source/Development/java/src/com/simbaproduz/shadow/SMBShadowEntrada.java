package com.simbaproduz.shadow;

import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.network.GameServer;

public final class SMBShadowEntrada {
    private static boolean iniciada;
    private static volatile boolean pronta;
    private static volatile String motivo = "nao_iniciada";
    private static volatile String carga = "";
    private static Boolean ultimoPedido;

    private SMBShadowEntrada() {
    }

    static synchronized void iniciar() {
        if (iniciada) {
            return;
        }
        iniciada = true;
        try {
            iniciarAgora();
        } catch (Throwable erro) {
            motivo = "entrada_" + erro.getClass().getSimpleName();
            SMBShadowEstado.falhar("entrada", erro);
        }
    }

    private static void iniciarAgora() {
        if (GameServer.server) {
            motivo = "servidor";
            avisar("servidor: o SMB SHADOW e so do cliente, nada a fazer");
            return;
        }
        SMBShadowEstado.ligar(false);
        carga = SMBShadowEncaixe.preCarregar();
        String falta = SMBShadowEncaixe.conferirMetodos();
        if (!falta.isEmpty()) {
            motivo = "encaixe";
            SMBShadowEstado.falhar("encaixe", new IllegalStateException(falta));
            return;
        }
        pronta = true;
        motivo = "pronta";
        avisar("ZombieBuddy: classes do jogo carregadas antes dos @Patch " + carga + "; metodos e campos conferidos");
    }

    static boolean pronta() {
        return pronta;
    }

    private static void avisar(String texto) {
        System.out.println("[SMB SHADOW] " + texto);
    }

    @LuaMethod(name = "smbShadowLigar", global = true)
    public static boolean smbShadowLigar(boolean ligado, String origem) {
        synchronized (SMBShadowEntrada.class) {
            if (!pronta || origem == null || origem.isBlank()) {
                return false;
            }
            SMBShadowEstado.ligar(ligado);
            if (!ligado) {
                SMBShadowGancho.aoDesligar();
            }
            if (ultimoPedido == null || ultimoPedido != ligado) {
                avisar((ligado ? "ligado" : "desligado") + " por " + origem);
            }
            ultimoPedido = ligado;
            return true;
        }
    }

    @LuaMethod(name = "smbShadowConferirEncaixe", global = true)
    public static String smbShadowConferirEncaixe() {
        if (!pronta) {
            return motivo;
        }
        return SMBShadowEncaixe.conferirAgindo();
    }

    @LuaMethod(name = "smbShadowEntradaEstado", global = true)
    public static String smbShadowEntradaEstado() {
        return "carregador=ZombieBuddy;forma=patch;pronta=" + pronta + ";motivo=" + motivo + ";carga=" + carga
                + ";encaixe=" + SMBShadowEncaixe.conferencia() + ";contas=" + SMBShadowEncaixe.contas();
    }
}
