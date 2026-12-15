package com.simbaproduz.shadow;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

final class SMBShadowProgramas {
    static final String TELA = "SMB_SHADOW_Tela";
    static final String RESOLVER = "SMB_SHADOW_Resolver";
    static final String PLANO = "SMB_SHADOW_Plano";
    static final String RELEVO = "SMB_SHADOW_Relevo";
    static final String ARVORE = "SMB_SHADOW_Arvore";
    static final String CORPO = "SMB_SHADOW_Corpo";
    static final String CORPO_FIXO = "SMB_SHADOW_CorpoFixo";
    static final String CORPO_BLOCO = "SMB_SHADOW_CorpoBloco";
    static final String HELI = "SMB_HELI";
    static final String LUZES_HELI = "SMB_LUZES SMB_HELI";
    static final String MASCARA = "SMB_SHADOW_Mascara";
    static final String GROSSO1 = "SMB_SHADOW_Grosso1";
    static final String GROSSO2 = "SMB_SHADOW_Grosso2";
    static final String LUZES = "SMB_LUZES";
    static final String DENTRO = "SMB_DENTRO";
    static final String LUZES_DENTRO = "SMB_LUZES SMB_DENTRO";
    private static final String DIRETORIO_SHADE = "com/simbaproduz/shadow/shaders/";

    private final Map<String, Programa> programas = new HashMap<>();

    static final class Programa {
        final int id;
        private final Map<String, Integer> locais = new HashMap<>();

        Programa(int id) {
            this.id = id;
        }

        int local(String nome) {
            Integer l = locais.get(nome);
            if (l == null) {
                l = GL20.glGetUniformLocation(id, nome);
                locais.put(nome, l);
            }
            return l;
        }
    }

    Programa obter(String vert, String frag) {
        return obter(vert, frag, "");
    }

    Programa obter(String vert, String frag, String definicao) {
        if ((RESOLVER.equals(frag) || GROSSO1.equals(frag)) && SMBShadowEstado.semGatherTeste()) {
            definicao = (definicao + " SMB_SEM_GATHER").trim();
        }
        String chave = vert + "|" + frag + "|" + definicao;
        Programa p = programas.get(chave);
        if (p == null) {
            p = compilar(vert, frag, definicao);
            programas.put(chave, p);
        }
        return p;
    }

    static String definir(String fonte, String definicao) {
        if (definicao.isEmpty()) {
            return fonte;
        }
        int corte = 0;
        int linhas = 0;
        while (corte < fonte.length()) {
            int fim = fonte.indexOf('\n', corte);
            if (fim < 0) {
                break;
            }
            String linha = fonte.substring(corte, fim).trim();
            if (!(linha.startsWith("#version") || linha.startsWith("#extension")) || linhas > 4) {
                break;
            }
            corte = fim + 1;
            linhas++;
        }
        StringBuilder defs = new StringBuilder();
        for (String d : definicao.trim().split("\\s+")) {
            defs.append("#define ").append(d).append(" 1\n");
        }
        return fonte.substring(0, corte) + defs + fonte.substring(corte);
    }

    void liberar() {
        for (Programa p : programas.values()) {
            GL20.glDeleteProgram(p.id);
        }
        programas.clear();
    }

    private static String caminhoGather = "";

    private static void avisarGather(String definicao) {
        boolean temExtensao = org.lwjgl.opengl.GL.getCapabilities().GL_ARB_texture_gather;
        String caminho = definicao.contains("SMB_SEM_GATHER") ? "reserva com 4 leituras (forcado pela chave de teste)"
                : temExtensao ? "textureGather (GL_ARB_texture_gather)" : "reserva com 4 leituras (o driver nao anuncia GL_ARB_texture_gather)";
        if (!caminho.equals(caminhoGather)) {
            caminhoGather = caminho;
            System.out.println("[SMB SHADOW] leitura do mapa de sombra: " + caminho);
        }
    }

    private Programa compilar(String vert, String frag, String definicao) {
        if (RESOLVER.equals(frag)) {
            avisarGather(definicao);
        }
        int vs = unidade(GL20.GL_VERTEX_SHADER, ler(vert + ".vert"), vert);
        int fs = unidade(GL20.GL_FRAGMENT_SHADER, definir(ler(frag + ".frag"), definicao), frag);
        int programa = GL20.glCreateProgram();
        GL20.glAttachShader(programa, vs);
        GL20.glAttachShader(programa, fs);
        GL20.glLinkProgram(programa);
        GL20.glDetachShader(programa, vs);
        GL20.glDetachShader(programa, fs);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(programa, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(programa);
            GL20.glDeleteProgram(programa);
            throw new IllegalStateException("shader_link_" + vert + "_" + frag + ":" + limpar(log));
        }
        return new Programa(programa);
    }

    private static int unidade(int tipo, String fonte, String nome) {
        int id = GL20.glCreateShader(tipo);
        GL20.glShaderSource(id, fonte);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(id);
            GL20.glDeleteShader(id);
            throw new IllegalStateException("shader_compile_" + nome + ":" + limpar(log));
        }
        return id;
    }

    private static String limpar(String log) {
        if (log == null) {
            return "";
        }
        String s = log.replace('\n', ' ').replace('\r', ' ');
        return s.length() > 300 ? s.substring(0, 300) : s;
    }

    static String ler(String arquivo) {
        URL raiz = SMBShadowProgramas.class.getProtectionDomain().getCodeSource().getLocation();
        String origem = raiz.toExternalForm();
        boolean classesAvulsas = origem.endsWith("/");
        String prefixo = classesAvulsas ? origem : "jar:" + origem + "!/";
        try (InputStream in = URI.create(prefixo + DIRETORIO_SHADE + arquivo).toURL().openStream()) {
            String fonte = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            SMBShadowEstado.shader(classesAvulsas ? "classes_bancada" : "modulo");
            return fonte;
        } catch (FileNotFoundException erro) {
            throw new IllegalStateException("shader_ausente_" + arquivo, erro);
        } catch (IOException erro) {
            throw new IllegalStateException("shader_ilegivel_" + arquivo, erro);
        }
    }
}
