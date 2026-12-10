package com.simbaproduz.shadow;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import zombie.Lua.LuaManager;

final class SMBShadowFotoTabela {
    record Tabela(String nome, int lado, float[] minimo, float[] maximo, float[] cores) {
    }

    private static final Pattern NOME = Pattern.compile("[\\p{L}\\p{N} _().-]{1,100}\\.cube", Pattern.CASE_INSENSITIVE);
    private static final int MAXIMO_BYTES = 24 * 1024 * 1024;

    private SMBShadowFotoTabela() {
    }

    private static Path pasta() {
        return Path.of(LuaManager.getLuaCacheDir(), "SMB_SHADOW_Foto", "tabelas");
    }

    static String listar() {
        try {
            Path pasta = pasta();
            Files.createDirectories(pasta);
            try (var itens = Files.list(pasta)) {
                return itens.filter(Files::isRegularFile).map(p -> p.getFileName().toString())
                        .filter(n -> NOME.matcher(n).matches()).sorted(String.CASE_INSENSITIVE_ORDER).limit(128)
                        .collect(Collectors.joining(";"));
            }
        } catch (IOException | SecurityException erro) {
            return "";
        }
    }

    static Tabela abrir(String nome) throws IOException {
        if (!NOME.matcher(nome).matches()) {
            throw new IOException("nome");
        }
        Path pasta = pasta();
        if (!Files.isDirectory(pasta)) {
            throw new IOException("ausente");
        }
        Path arquivo = pasta.resolve(nome);
        if (!Files.isRegularFile(arquivo) || !arquivo.toRealPath().startsWith(pasta.toRealPath())) {
            throw new IOException("ausente");
        }
        if (Files.size(arquivo) > MAXIMO_BYTES) {
            throw new IOException("tamanho");
        }
        try (var leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            return parse(nome, leitor);
        }
    }

    static Tabela parse(String nome, BufferedReader leitor) throws IOException {
        int lado = 0;
        int lidos = 0;
        float[] minimo = {0, 0, 0};
        float[] maximo = {1, 1, 1};
        boolean temMinimo = false;
        boolean temMaximo = false;
        float[] valores = null;
        String linha;
        while ((linha = leitor.readLine()) != null) {
            linha = linha.replace("\uFEFF", "").split("#", 2)[0].strip();
            if (linha.isEmpty()) {
                continue;
            }
            if (linha.length() > 2048) {
                throw new IOException("formato");
            }
            String[] partes = linha.split("\\s+");
            switch (partes[0].toUpperCase(Locale.ROOT)) {
                case "TITLE" -> {
                    if (lidos != 0) {
                        throw new IOException("formato");
                    }
                }
                case "LUT_3D_SIZE" -> {
                    if (lado != 0 || partes.length != 2) {
                        throw new IOException("formato");
                    }
                    try {
                        lado = Integer.parseInt(partes[1]);
                    } catch (NumberFormatException erro) {
                        throw new IOException("formato", erro);
                    }
                    if (lado < 2 || lado > 65) {
                        throw new IOException("tamanho");
                    }
                    valores = new float[lado * lado * lado * 3];
                }
                case "DOMAIN_MIN" -> {
                    if (temMinimo || lidos != 0) {
                        throw new IOException("formato");
                    }
                    minimo = lerTripla(partes, 1);
                    temMinimo = true;
                }
                case "DOMAIN_MAX" -> {
                    if (temMaximo || lidos != 0) {
                        throw new IOException("formato");
                    }
                    maximo = lerTripla(partes, 1);
                    temMaximo = true;
                }
                default -> {
                    if (valores == null || lidos >= valores.length) {
                        throw new IOException("formato");
                    }
                    float[] linhaCor = lerTripla(partes, 0);
                    System.arraycopy(linhaCor, 0, valores, lidos, 3);
                    lidos += 3;
                }
            }
        }
        if (valores == null || lidos != valores.length) {
            throw new IOException("formato");
        }
        for (int i = 0; i < 3; i++) {
            if (maximo[i] - minimo[i] < 0.0001f) {
                throw new IOException("dominio");
            }
        }
        return new Tabela(nome, lado, minimo, maximo, valores);
    }

    private static float[] lerTripla(String[] partes, int inicio) throws IOException {
        if (partes.length != inicio + 3) {
            throw new IOException("formato");
        }
        float[] rgb = new float[3];
        try {
            for (int i = 0; i < 3; i++) {
                rgb[i] = Float.parseFloat(partes[inicio + i]);
            }
        } catch (NumberFormatException erro) {
            throw new IOException("formato", erro);
        }
        for (float v : rgb) {
            if (!Float.isFinite(v) || Math.abs(v) > 32) {
                throw new IOException("dominio");
            }
        }
        return Arrays.copyOf(rgb, 3);
    }
}
