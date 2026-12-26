package com.simbaproduz.shadow;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import zombie.characters.IsoPlayer;
import zombie.core.textures.Texture;
import zombie.iso.IsoCamera;
import zombie.iso.IsoChunk;
import zombie.iso.IsoGridSquare;
import zombie.iso.PlayerCamera;

public final class SMBShadowEncaixe {
    static final String CELULA = "zombie.iso.fboRenderChunk.FBORenderCell";
    static final String CHUNK = "zombie.iso.IsoChunk";
    static final String SOMBRAS = "zombie.iso.fboRenderChunk.FBORenderShadows";
    static final String ILUMINACAO = "zombie.iso.LightingJNI$JNILighting";
    static final String CAMERA = "zombie.iso.PlayerCamera";
    static final String PERSONAGEM = "zombie.characters.IsoGameCharacter";
    static final String ANIMAL = "zombie.characters.animals.IsoAnimal";
    static final String VEICULO = "zombie.vehicles.BaseVehicle";
    static final String[] ALVOS = {CELULA, CHUNK, SOMBRAS, ILUMINACAO, CAMERA, PERSONAGEM, ANIMAL, VEICULO};
    static final String[] HERDAM_A_SOMBRA = {"zombie.characters.IsoLivingCharacter", "zombie.characters.IsoPlayer",
        "zombie.characters.IsoZombie", "zombie.characters.IsoSurvivor"};
    static final int QUADROS_PARA_CONFERIR = 600;
    static final long TOQUE_NIVEL = 8192L;
    static final int AGUA = 0;
    static final int CORPOS = 1;
    static final int JOGADOR = 2;
    static final int MOVENDO = 3;
    static final int SOMBRA_PERSONAGEM = 4;
    static final int SOMBRA_ANIMAL = 5;
    static final int SOMBRA_VEICULO = 6;
    static final int FIM = 7;
    static final int MANCHA = 8;
    static final int NIVEL = 9;
    static final int NIVEIS = 10;
    static final int LUZ = 11;
    static final int CENTRO = 12;
    static final String[] NOMES = {"agua", "corpos", "jogador", "movendo", "sombraPersonagem", "sombraAnimal", "sombraVeiculo",
        "fim", "mancha", "nivel", "niveis", "luz", "centro"};
    static final int[] EXIGIDOS = {AGUA, CORPOS, JOGADOR, MOVENDO, SOMBRA_PERSONAGEM, FIM, MANCHA, LUZ, CENTRO};
    private static final int SEM_TICK = Integer.MIN_VALUE;
    private static final int VISTO_PODERIA = 4;
    private static final long[] CONTAS = new long[NOMES.length];
    private static final ThreadLocal<int[]> MARCA = ThreadLocal.withInitial(() -> new int[1]);
    private static volatile Field tick;
    private static volatile Field jogadorDaLuz;
    private static volatile Field quadrado;
    private static volatile Field vertices;
    private static volatile Field quantas;
    private static volatile Field lista;
    private static volatile Field visao;
    private static int quadroInicial = -1;
    private static boolean pendente = true;
    private static volatile String conferencia = "esperando";

    private SMBShadowEncaixe() {
    }

    public static void agua(int jogador) {
        CONTAS[AGUA]++;
        SMBShadowGancho.smbAntesDaAgua(jogador);
    }

    public static void corpos() {
        CONTAS[CORPOS]++;
        SMBShadowGancho.smbAntesDosCorpos();
    }

    public static void jogador(Object jogador) {
        CONTAS[JOGADOR]++;
        SMBShadowGancho.smbObjeto(jogador);
    }

    public static void entrarMovendo() {
        CONTAS[MOVENDO]++;
        MARCA.get()[0]++;
    }

    public static void sairMovendo() {
        int[] marca = MARCA.get();
        if (marca[0] > 0) {
            marca[0]--;
        }
    }

    public static void sombraPersonagem(Object personagem) {
        CONTAS[SOMBRA_PERSONAGEM]++;
        if (MARCA.get()[0] > 0) {
            SMBShadowGancho.smbObjeto(personagem);
        }
    }

    public static void sombraAnimal(Object animal) {
        CONTAS[SOMBRA_ANIMAL]++;
        if (MARCA.get()[0] > 0) {
            SMBShadowGancho.smbObjeto(animal);
        }
    }

    public static void sombraVeiculo(Object veiculo) {
        CONTAS[SOMBRA_VEICULO]++;
        if (MARCA.get()[0] > 0) {
            SMBShadowGancho.smbObjeto(veiculo);
        }
    }

    public static void fimDoMundo() {
        CONTAS[FIM]++;
        SMBShadowGancho.smbFimDoMundo();
    }

    static long quadrosDoMundo() {
        return CONTAS[FIM];
    }

    public static float mancha(float ox, float oy, float oz, float x0, float y0, float x1, float y1, float x2, float y2,
            float x3, float y3, float a, boolean veiculo) {
        CONTAS[MANCHA]++;
        return SMBShadowGancho.smbMancha(ox, oy, oz, x0, y0, x1, y1, x2, y2, x3, y3, a, veiculo);
    }

    public static void nivel(Object chunk, int nivel, long flags) {
        CONTAS[NIVEL]++;
        SMBShadowInvalidacao.smbNivel(chunk, nivel, flags);
    }

    public static void niveis(Object chunk, long flags) {
        CONTAS[NIVEIS]++;
        SMBShadowInvalidacao.smbTodos(chunk, flags);
    }

    public static int luzAntes(Object luz) {
        CONTAS[LUZ]++;
        Field campo = tick;
        if (campo == null || !SMBShadowLuzes.armado()) {
            return SEM_TICK;
        }
        try {
            return campo.getInt(luz);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            pararLuz(erro);
            return SEM_TICK;
        }
    }

    public static void luzDepois(Object luz, int antes) {
        Field campo = tick;
        if (antes == SEM_TICK || campo == null) {
            return;
        }
        try {
            if (campo.getInt(luz) == antes) {
                return;
            }
            Field olhar = visao;
            boolean visivel = olhar == null || (olhar.getByte(luz) & VISTO_PODERIA) != 0;
            SMBShadowLuzes.smbQuadrado((IsoGridSquare) quadrado.get(luz), jogadorDaLuz.getInt(luz), (int[]) vertices.get(luz),
                    quantas.getInt(luz), (IsoGridSquare.ResultLight[]) lista.get(luz), visivel);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            pararLuz(erro);
        }
    }

    public static void centro(PlayerCamera camera) {
        CONTAS[CENTRO]++;
        SMBShadowCamera.smbAntesDeCentralizar(camera);
    }

    private static void pararLuz(Throwable erro) {
        tick = null;
        SMBShadowEstado.falhar("encaixe_luz", erro);
    }

    static String preCarregar() {
        ClassLoader carregador = ClassLoader.getSystemClassLoader();
        int ok = 0;
        StringBuilder faltou = new StringBuilder();
        for (String nome : ALVOS) {
            try {
                Class.forName(nome, false, carregador);
                ok++;
            } catch (ClassNotFoundException | LinkageError erro) {
                faltou.append(' ').append(nome);
            }
        }
        return ok + "/" + ALVOS.length + faltou;
    }

    static String conferirMetodos() {
        StringBuilder falta = new StringBuilder();
        MethodType nada = MethodType.methodType(void.class);
        MethodType tresNumeros = MethodType.methodType(void.class, float.class, float.class, float.class);
        Class<?>[] mancha = new Class<?>[17];
        for (int i = 0; i < 15; i++) {
            mancha[i] = float.class;
        }
        mancha[15] = Texture.class;
        mancha[16] = boolean.class;
        metodo(falta, CELULA, "renderWater", MethodType.methodType(void.class, int.class));
        metodo(falta, CELULA, "renderPlayers", MethodType.methodType(void.class, int.class));
        metodo(falta, CELULA, "renderPlayer", MethodType.methodType(void.class, int.class, IsoPlayer.class));
        metodo(falta, CELULA, "renderMovingObjects", nada);
        metodo(falta, SOMBRAS, "endRender", nada);
        metodo(falta, SOMBRAS, "addShadow", MethodType.methodType(void.class, mancha));
        metodo(falta, CHUNK, "invalidateRenderChunkLevel", MethodType.methodType(void.class, int.class, long.class));
        metodo(falta, CHUNK, "invalidateRenderChunkLevels", MethodType.methodType(void.class, long.class));
        metodo(falta, ILUMINACAO, "updateFBORenderChunk", nada);
        metodo(falta, CAMERA, "center", nada);
        metodo(falta, PERSONAGEM, "renderShadow", tresNumeros);
        metodo(falta, ANIMAL, "renderShadow", tresNumeros);
        metodo(falta, VEICULO, "renderShadow", nada);
        for (String nome : HERDAM_A_SOMBRA) {
            String dono = dono(nome, "renderShadow", tresNumeros);
            if (!PERSONAGEM.equals(dono)) {
                falta.append("sombra_propria_").append(curto(nome)).append(':').append(dono).append(' ');
            }
        }
        try {
            Class<?> luz = Class.forName(ILUMINACAO, false, ClassLoader.getSystemClassLoader());
            Field t = campo(luz, "updateTick", int.class);
            Field j = campo(luz, "playerIndex", int.class);
            Field q = campo(luz, "square", IsoGridSquare.class);
            Field v = campo(luz, "cacheVertLight", int[].class);
            Field n = campo(luz, "lightsCount", int.class);
            Field l = campo(luz, "lights", IsoGridSquare.ResultLight[].class);
            jogadorDaLuz = j;
            quadrado = q;
            vertices = v;
            quantas = n;
            lista = l;
            tick = t;
            try {
                visao = campo(luz, "vis", byte.class);
            } catch (ReflectiveOperationException | RuntimeException erro) {
                visao = null;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falta.append("campo_luz:").append(erro.getClass().getSimpleName()).append(':').append(erro.getMessage()).append(' ');
        }
        return falta.toString().trim();
    }

    private static void metodo(StringBuilder falta, String classe, String nome, MethodType tipo) {
        String dono = dono(classe, nome, tipo);
        if (!classe.equals(dono)) {
            falta.append("metodo_").append(curto(classe)).append('.').append(nome).append(':').append(dono).append(' ');
        }
    }

    private static String dono(String classe, String nome, MethodType tipo) {
        try {
            Class<?> c = Class.forName(classe, false, ClassLoader.getSystemClassLoader());
            MethodHandles.Lookup acesso = MethodHandles.privateLookupIn(c, MethodHandles.lookup());
            MethodHandle h = acesso.findVirtual(c, nome, tipo);
            return acesso.revealDirect(h).getDeclaringClass().getName();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            return "ausente";
        }
    }

    private static Field campo(Class<?> classe, String nome, Class<?> tipo) throws NoSuchFieldException {
        Field f = classe.getDeclaredField(nome);
        if (f.getType() != tipo || Modifier.isStatic(f.getModifiers())) {
            throw new NoSuchFieldException(nome + ":" + f.getType().getName());
        }
        f.setAccessible(true);
        return f;
    }

    static synchronized String conferirAgindo() {
        if (!pendente) {
            return conferencia;
        }
        if (!SMBShadowEstado.ligado()) {
            quadroInicial = -1;
            return conferencia;
        }
        int quadro = IsoCamera.frameState.frameCount;
        if (quadroInicial < 0) {
            quadroInicial = quadro;
            return conferencia;
        }
        if (quadro - quadroInicial < QUADROS_PARA_CONFERIR) {
            return conferencia;
        }
        StringBuilder falta = new StringBuilder();
        for (int i : EXIGIDOS) {
            if (CONTAS[i] == 0L) {
                falta.append(NOMES[i]).append(',');
            }
        }
        if (falta.length() == 0 && CONTAS[NIVEL] + CONTAS[NIVEIS] == 0L) {
            String nivel = tocarNivel(quadro);
            if (nivel == null) {
                return conferencia;
            }
            falta.append(nivel);
        }
        pendente = false;
        if (falta.length() == 0) {
            conferencia = "ok";
            System.out.println("[SMB SHADOW] ZombieBuddy: os @Patch agiram em " + (quadro - quadroInicial) + " quadros; " + contas());
        } else {
            conferencia = "sem_efeito:" + falta;
            System.out.println("[SMB SHADOW] ZombieBuddy: @Patch sem efeito em " + (quadro - quadroInicial) + " quadros; " + contas());
            SMBShadowEstado.falhar("encaixe", new IllegalStateException("sem_efeito " + falta));
        }
        return conferencia;
    }

    private static String tocarNivel(int quadro) {
        IsoPlayer jogador = IsoPlayer.getInstance();
        IsoGridSquare q = jogador == null ? null : jogador.getCurrentSquare();
        IsoChunk chunk = q == null ? null : q.getChunk();
        if (chunk == null) {
            return null;
        }
        long antes = CONTAS[NIVEL] + CONTAS[NIVEIS];
        chunk.invalidateRenderChunkLevel(q.getZ(), TOQUE_NIVEL);
        boolean agiu = CONTAS[NIVEL] + CONTAS[NIVEIS] > antes;
        System.out.println("[SMB SHADOW] ZombieBuddy: o jogo nao invalidou nivel em " + (quadro - quadroInicial)
                + " quadros; chamada de conferencia " + (agiu ? "contada" : "sem efeito"));
        return agiu ? "" : "nivel,";
    }

    static String conferencia() {
        return conferencia;
    }

    static String contas() {
        StringBuilder s = new StringBuilder(160);
        for (int i = 0; i < NOMES.length; i++) {
            s.append(NOMES[i]).append(':').append(CONTAS[i]).append(i + 1 < NOMES.length ? "," : "");
        }
        return s.toString();
    }

    private static String curto(String nome) {
        return nome.substring(Math.max(nome.lastIndexOf('.'), nome.lastIndexOf('$')) + 1);
    }
}
