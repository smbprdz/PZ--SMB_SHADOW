package com.simbaproduz.shadow.helicoptero;

import java.nio.BufferOverflowException;
import java.nio.ByteBuffer;
import java.nio.ReadOnlyBufferException;

public final class LeitorSave {
    public static final int TAMANHO_BYTES = 13;
    public static final int ESTADOS = 4;
    public static final float LIMITE_COORDENADA = 100000f;

    public enum Resultado {
        OK,
        TAMANHO_DIFERENTE,
        ATIVO_INVALIDO,
        ESTADO_INVALIDO,
        COORDENADA_INVALIDA,
        ESCRITOR_FALHOU
    }

    @FunctionalInterface
    public interface Escritor {
        void escrever(ByteBuffer destino);
    }

    private final ByteBuffer buffer = ByteBuffer.allocate(64);

    public Resultado capturar(Escritor escritor, AmostraHeli saida) {
        buffer.clear();
        try {
            escritor.escrever(buffer);
        } catch (BufferOverflowException | ReadOnlyBufferException | IllegalStateException | NullPointerException e) {
            return Resultado.ESCRITOR_FALHOU;
        }
        buffer.flip();
        return decodificar(buffer, saida);
    }

    public static Resultado decodificar(ByteBuffer origem, AmostraHeli saida) {
        if (origem.remaining() != TAMANHO_BYTES) {
            return Resultado.TAMANHO_DIFERENTE;
        }
        int base = origem.position();
        byte ativo = origem.get(base);
        int estado = origem.getInt(base + 1);
        float x = origem.getFloat(base + 5);
        float y = origem.getFloat(base + 9);
        if (ativo != 0 && ativo != 1) {
            return Resultado.ATIVO_INVALIDO;
        }
        if (estado < 0 || estado >= ESTADOS) {
            return Resultado.ESTADO_INVALIDO;
        }
        if (!coordenadaValida(x) || !coordenadaValida(y)) {
            return Resultado.COORDENADA_INVALIDA;
        }
        saida.ativo = ativo == 1;
        saida.estado = estado;
        saida.x = x;
        saida.y = y;
        return Resultado.OK;
    }

    private static boolean coordenadaValida(float v) {
        return v == v && Math.abs(v) <= LIMITE_COORDENADA;
    }
}
