package com.simbaproduz.shadow;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class SMBShadowInvalidacao {
    static final long FORMA = 64L | 128L | 256L | 512L | 4096L;
    static final java.util.concurrent.atomic.AtomicLongArray TIPOS = new java.util.concurrent.atomic.AtomicLongArray(4);
    static final int TODOS_OS_NIVEIS = Integer.MIN_VALUE;
    private static final int LIMITE = 65536;
    private static final ConcurrentLinkedQueue<Evento> FILA = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger TAMANHO = new AtomicInteger();
    private static volatile boolean transbordou;

    record Evento(Object chunk, int nivel) {
    }

    private SMBShadowInvalidacao() {
    }

    public static void smbNivel(Object chunk, int nivel, long flags) {
        if ((flags & FORMA) == 0L || !SMBShadowEstado.ligado()) {
            return;
        }
        contar(flags);
        empilhar(chunk, nivel);
    }

    public static void smbTodos(Object chunk, long flags) {
        if ((flags & FORMA) == 0L || !SMBShadowEstado.ligado()) {
            return;
        }
        contar(flags);
        empilhar(chunk, TODOS_OS_NIVEIS);
    }

    private static void contar(long flags) {
        for (int i = 0; i < 4; i++) {
            if ((flags & (64L << i)) != 0L) {
                TIPOS.incrementAndGet(i);
            }
        }
    }

    static String tipos() {
        return "add" + TIPOS.get(0) + ":rem" + TIPOS.get(1) + ":mod" + TIPOS.get(2) + ":criar" + TIPOS.get(3);
    }

    private static void empilhar(Object chunk, int nivel) {
        if (chunk == null) {
            return;
        }
        SMBShadowEstado.invalidacoes.incrementAndGet();
        if (TAMANHO.incrementAndGet() > LIMITE) {
            TAMANHO.decrementAndGet();
            transbordou = true;
            return;
        }
        FILA.add(new Evento(chunk, nivel));
    }

    static Evento proximo() {
        Evento e = FILA.poll();
        if (e != null) {
            TAMANHO.decrementAndGet();
        }
        return e;
    }

    static boolean consumirTransbordo() {
        if (!transbordou) {
            return false;
        }
        transbordou = false;
        return true;
    }

    static int limpar() {
        int n = 0;
        while (proximo() != null) {
            n++;
        }
        transbordou = false;
        return n;
    }
}
