package com.simbaproduz.shadow;

import java.util.ArrayList;
import java.util.List;
import zombie.core.Core;
import zombie.core.SpriteRenderer;
import zombie.core.opengl.RenderSettings;
import zombie.core.properties.PropertyContainer;
import zombie.core.sprite.GenericSpriteRenderState;
import zombie.iso.IsoMovingObject;
import zombie.vehicles.BaseVehicle;
import zombie.iso.IsoCamera;
import zombie.iso.IsoCell;
import zombie.iso.IsoChunkMap;
import zombie.iso.IsoGridSquare;
import zombie.iso.IsoObject;
import zombie.iso.IsoWorld;
import zombie.iso.PlayerCamera;
import zombie.iso.SpriteDetails.IsoFlagType;
import zombie.iso.sprite.IsoSprite;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;

public final class SMBShadowGancho {
    private SMBShadowGancho() {
    }

    private static final double[] VAZIO = new double[0];
    private static final String[] SEM_ROTULO = new String[0];
    static final int PEGADA = 12;
    private static final double CORPO_PIXELS = 36.0;
    private static GenericSpriteRenderState estadoCorpos;
    private static int inicioCorpos = -1;
    private static Object objetoAtual;
    private static float[] pegadas = new float[PEGADA * 256];
    private static int nPegadas;
    private static volatile float fadeMancha;

    public static void smbAntesDosCorpos() {
        objetoAtual = null;
        nPegadas = 0;
        VAGAS.comecar(SMBShadowEstado.corposMax(), SMBShadowEstado.solEstavel());
        estadoCorpos = null;
        inicioCorpos = -1;
        int modo = SMBShadowEstado.modo();
        if (!SMBShadowEstado.ligado() || !SMBShadowEstado.comSombra(modo)) {
            return;
        }
        GenericSpriteRenderState e = SpriteRenderer.instance.states.getPopulatingActiveState();
        estadoCorpos = e;
        inicioCorpos = e.numSprites;
    }

    private static final SMBShadowVagas VAGAS = new SMBShadowVagas();

    private static float menor(float[] v, int n, int k) {
        int de = 0;
        int ate = n - 1;
        while (de < ate) {
            float pivo = v[(de + ate) >>> 1];
            int i = de;
            int j = ate;
            while (i <= j) {
                while (v[i] < pivo) {
                    i++;
                }
                while (v[j] > pivo) {
                    j--;
                }
                if (i <= j) {
                    float t = v[i];
                    v[i] = v[j];
                    v[j] = t;
                    i++;
                    j--;
                }
            }
            if (k <= j) {
                ate = j;
            } else if (k >= i) {
                de = i;
            } else {
                return v[k];
            }
        }
        return v[k];
    }

    static float menorPublico(float[] v, int n, int k) {
        return menor(v, n, k);
    }

    public static void smbObjeto(Object objeto) {
        objetoAtual = inicioCorpos >= 0 ? objeto : null;
    }

    public static void smbSombraPersonagem(IsoGameCharacter personagem, float x, float y, float z) {
        smbObjeto(personagem);
        personagem.renderShadow(x, y, z);
    }

    public static void smbSombraVeiculo(BaseVehicle veiculo) {
        smbObjeto(veiculo);
        veiculo.renderShadow();
    }

    public static float smbMancha(float ox, float oy, float oz, float x0, float y0, float x1, float y1, float x2, float y2,
            float x3, float y3, float a, boolean veiculo) {
        if (inicioCorpos < 0 || a <= 0.0f) {
            return a;
        }
        float fade = fadeMancha;
        Object o = objetoAtual;
        if ((fade <= 0.0f && !SMBShadowLuzes.armado()) || !(o instanceof IsoMovingObject m) || Math.abs(m.getX() - ox) > 0.01f
                || Math.abs(m.getY() - oy) > 0.01f) {
            return a;
        }
        boolean ehVeiculo = o instanceof BaseVehicle;
        if (ehVeiculo != veiculo || (ehVeiculo ? !SMBShadowEstado.veiculos() : !SMBShadowEstado.corpos())) {
            return a;
        }
        if (!ehVeiculo && CORPO_PIXELS / Math.max(0.05f, Core.getInstance().getZoom(IsoCamera.frameState.playerIndex)) < SMBShadowEstado.corpoPixels()) {
            return a;
        }
        if (!ehVeiculo) {
            int max = SMBShadowEstado.corposMax();
            if (max > 0) {
                float dx = ox - IsoCamera.frameState.camCharacterX;
                float dy = oy - IsoCamera.frameState.camCharacterY;
                if (!VAGAS.oferecer(o, dx * dx + dy * dy)) {
                    return a;
                }
            }
        }
        int i = nPegadas * PEGADA;
        if (i + PEGADA > pegadas.length) {
            pegadas = java.util.Arrays.copyOf(pegadas, pegadas.length * 2);
        }
        float[] p = pegadas;
        p[i] = ox;
        p[i + 1] = oy;
        p[i + 2] = oz;
        p[i + 3] = x0;
        p[i + 4] = y0;
        p[i + 5] = x1;
        p[i + 6] = y1;
        p[i + 7] = x2;
        p[i + 8] = y2;
        p[i + 9] = x3;
        p[i + 10] = y3;
        p[i + 11] = ehVeiculo ? 1.0f : 0.0f;
        nPegadas++;
        float fadeLuz = 0.0f;
        if (SMBShadowLuzes.armado()) {
            if (!ehVeiculo) {
                fadeLuz = SMBShadowLuzes.coberturaMancha(ox, oy, oz, -1);
            } else if (SMBShadowEstado.manchaVeiculo() && o instanceof BaseVehicle v) {
                fadeLuz = (1.0f - SMBShadowEstado.MANCHA_VEICULO_CONTATO) * SMBShadowLuzes.coberturaMancha(ox, oy, oz, v.vehicleId);
            }
        }
        IsoGridSquare sq = m.getCurrentSquare();
        float fadeCeu = sq == null || sq.isOutside() ? fade : 0.0f;
        return a * (1.0f - Math.max(fadeCeu, fadeLuz));
    }

    public static void smbAntesDaAgua(int jogador) {
        if (SMBShadowEstado.ponto() == SMBShadowEstado.PONTO_AGUA) {
            executar(jogador);
        }
    }

    public static void smbFimDoMundo() {
        if (SMBShadowEstado.ponto() == SMBShadowEstado.PONTO_FIM) {
            executar(IsoCamera.frameState.playerIndex);
        }
    }

    private static void executar(int jogador) {
        if (!SMBShadowEstado.ligado()) {
            SMBShadowLuzes.armar(false);
            return;
        }
        boolean medir = SMBShadowMedidor.ligado();
        long inicio = medir ? System.nanoTime() : 0L;
        SMBShadowDesenhador d = null;
        try {
            SMBShadowEstado.ganchos.incrementAndGet();
            if (jogador < 0 || jogador > 3 || Core.safeMode) {
                SMBShadowEstado.recusar("jogador_ou_modo_seguro");
                return;
            }
            d = SMBShadowDesenhador.obter();
            objetoAtual = null;
            if (!preencher(d.retrato, jogador)) {
                d.postRender();
                return;
            }
            SpriteRenderer.instance.drawGeneric(d);
            d = null;
        } catch (Throwable erro) {
            SMBShadowEstado.falhar("gancho", erro);
            SMBShadowDesenhador.pedirLimpeza();
        } finally {
            if (d != null) {
                d.postRender();
            }
            if (medir) {
                SMBShadowMedidor.somar(SMBShadowMedidor.GANCHO, (System.nanoTime() - inicio) / 1000.0);
            }
        }
    }

    static void aoDesligar() {
        SMBShadowLuzes.armar(false);
        SMBShadowDesenhador.pedirLimpeza();
    }

    private static boolean preencher(SMBShadowRetrato r, int jogador) {
        PlayerCamera camera = IsoCamera.cameras[jogador];
        if (camera == null || IsoCamera.frameState.camCharacter == null) {
            return false;
        }
        r.geracao = SMBShadowEstado.geracao();
        r.jogador = jogador;
        r.modo = SMBShadowEstado.modo();
        r.medir = false;
        r.zoom = Core.getInstance().getZoom(jogador);
        r.zoomRegiao = zoomRegiao(jogador, r.zoom);
        r.offX = IsoCamera.getOffX(jogador);
        r.offY = IsoCamera.getOffY(jogador);
        r.camX = IsoCamera.frameState.camCharacterX;
        r.camY = IsoCamera.frameState.camCharacterY;
        r.camZ = IsoCamera.frameState.camCharacterZ;
        r.cwx = (int) Math.floor(r.camX / 8.0f);
        r.cwy = (int) Math.floor(r.camY / 8.0f);
        r.tremorX = camera.fixJigglyModelsSquareX;
        r.tremorY = camera.fixJigglyModelsSquareY;
        r.corrigirTremor = SMBShadowEstado.corrigirTremor();
        r.telaLargura = IsoCamera.getScreenWidth(jogador);
        r.telaAltura = IsoCamera.getScreenHeight(jogador);
        r.intensidade = SMBShadowEstado.intensidade();
        r.forcaEmPe = SMBShadowEstado.forcaEmPe();
        r.receber = SMBShadowEstado.receber();
        r.recuo = SMBShadowEstado.recuo();
        r.resolucao = SMBShadowEstado.resolucaoMapa();
        r.referencias = VAZIO;
        r.rotulos = SEM_ROTULO;
        r.cena = null;
        IsoCell celula = IsoWorld.instance.getCell();
        IsoChunkMap mapa = celula == null ? null : celula.chunkMap[jogador];
        r.nivelMin = mapa == null ? 0 : Math.max(-32, mapa.minHeight);
        r.nivelMax = mapa == null ? 0 : Math.min(31, mapa.maxHeight);
        SMBShadowLuz.preencher(r);
        SMBShadowEstado.luz(r.fonteLuz);
        dentro(r, jogador);
        boolean modoSombra = SMBShadowEstado.comSombra(r.modo);
        boolean sombra = modoSombra && r.luzAtiva != 0;
        fadeMancha = !sombra ? 0.0f : (float) (r.ehLua || !SMBShadowEstado.solLiso() ? SMBShadowConta.suave(0.05, 0.35, r.forca) : SMBShadowConta.suave(0.0, 0.8, r.forca));
        SMBShadowHeli.preencher(r, sombra);
        r.luzesSombra = SMBShadowEstado.luzesSombra();
        r.pesoLuzes = 1.0 - SMBShadowConta.suave(0.0, SMBShadowEstado.luzesSolMax(), r.fonteForcaSol);
        boolean luzes = modoSombra && r.luzesSombra > 0 && r.pesoLuzes > 0.001 && jogador == 0;
        SMBShadowLuzes.armar(luzes);
        r.luzesArmadas = luzes;
        r.nLuzes = 0;
        r.nRegistros = 0;
        if (luzes) {
            r.ambienteJogo = SMBShadowLuzes.ambienteJogo(jogador);
            SMBShadowLuzes.copiar(r);
        }
        r.corpoDe = -1;
        r.corpoAte = -1;
        r.estadoCorpos = null;
        r.nPegadas = 0;
        if ((sombra || luzes) && estadoCorpos != null && inicioCorpos >= 0 && nPegadas > 0) {
            r.estadoCorpos = estadoCorpos;
            r.corpoDe = inicioCorpos;
            r.corpoAte = estadoCorpos.numSprites;
            if (r.pegadas.length < nPegadas * PEGADA) {
                r.pegadas = new float[pegadas.length];
            }
            System.arraycopy(pegadas, 0, r.pegadas, 0, nPegadas * PEGADA);
            r.nPegadas = nPegadas;
        }
        estadoCorpos = null;
        inicioCorpos = -1;
        nPegadas = 0;
        r.zumbisCompletos = SMBShadowEstado.zumbisCompletos();
        r.arvores = SMBShadowEstado.arvores();
        SMBShadowMundo.vento(r);
        if (SMBShadowEstado.medidaPendente()) {
            r.medir = SMBShadowEstado.consumirMedir();
            referencias(r, celula);
        }
        if (modoSombra || r.medir) {
            r.cena = SMBShadowMundo.atualizar(r);
        }
        return true;
    }

    private static double zoomRegiao(int jogador, double zoom) {
        if (!SMBShadowEstado.solLiso()) {
            return zoom;
        }
        float alvo = Core.getInstance().offscreenBuffer.getTargetZoom(jogador);
        return alvo > zoom && alvo < 64.0f ? alvo : zoom;
    }

    private static void dentro(SMBShadowRetrato r, int jogador) {
        IsoPlayer p = jogador < IsoPlayer.players.length ? IsoPlayer.players[jogador] : null;
        IsoGridSquare sq = p == null ? null : p.getCurrentSquare();
        r.jogadorDentro = sq != null && !sq.isOutside();
        RenderSettings rs = RenderSettings.getInstance();
        RenderSettings.PlayerRenderSettings ps = rs == null ? null : rs.getPlayerSettings(jogador);
        if (ps == null) {
            r.ceuJogo = 1.0f;
            return;
        }
        float m = Math.max(ps.getRmod(), Math.max(ps.getGmod(), ps.getBmod()));
        r.ceuJogo = Math.max(0.0f, Math.min(1.0f, 2.0f * m * ps.getAmbient()));
    }

    private static void referencias(SMBShadowRetrato r, IsoCell celula) {
        List<double[]> pontos = new ArrayList<>();
        List<String> rotulos = new ArrayList<>();
        int px = (int) Math.floor(r.camX);
        int py = (int) Math.floor(r.camY);
        int pz = (int) Math.floor(r.camZ);
        for (int raio = 2; raio <= 6 && pontos.size() < 8; raio++) {
            for (int dy = -raio; dy <= raio && pontos.size() < 8; dy++) {
                for (int dx = -raio; dx <= raio && pontos.size() < 8; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != raio) {
                        continue;
                    }
                    IsoGridSquare sq = celula == null ? null : celula.getGridSquare(px + dx, py + dy, pz);
                    if (sq == null || sq.getFloor() == null || !sq.getMovingObjects().isEmpty()) {
                        continue;
                    }
                    if (soPiso(sq) && contar(rotulos, "piso") < 4) {
                        pontos.add(new double[] {sq.getX() + 0.5, sq.getY() + 0.5, pz});
                        rotulos.add("piso");
                    } else if (contar(rotulos, "parede") < 4) {
                        String parede = parede(sq);
                        if (parede.equals("W")) {
                            pontos.add(new double[] {sq.getX() + 0.045, sq.getY() + 0.5, pz + 0.5});
                            rotulos.add("parede");
                        } else if (parede.equals("N")) {
                            pontos.add(new double[] {sq.getX() + 0.5, sq.getY() + 0.06, pz + 0.5});
                            rotulos.add("parede");
                        }
                    }
                }
            }
        }
        r.referencias = new double[pontos.size() * 3];
        for (int i = 0; i < pontos.size(); i++) {
            System.arraycopy(pontos.get(i), 0, r.referencias, i * 3, 3);
        }
        r.rotulos = rotulos.toArray(new String[0]);
    }

    private static int contar(List<String> lista, String valor) {
        int n = 0;
        for (String s : lista) {
            if (s.equals(valor)) {
                n++;
            }
        }
        return n;
    }

    private static boolean soPiso(IsoGridSquare sq) {
        List<IsoObject> objetos = sq.getObjects();
        for (int i = 0; i < objetos.size(); i++) {
            IsoSprite sp = objetos.get(i).getSprite();
            if (sp == null) {
                return false;
            }
            PropertyContainer p = sp.getProperties();
            if (!(p.has(IsoFlagType.solidfloor) || p.has(IsoFlagType.FloorOverlay) || sp.renderLayer == 1)) {
                return false;
            }
        }
        return true;
    }

    private static String parede(IsoGridSquare sq) {
        List<IsoObject> objetos = sq.getObjects();
        for (int i = 0; i < objetos.size(); i++) {
            IsoSprite sp = objetos.get(i).getSprite();
            if (sp == null) {
                continue;
            }
            if (sp.cutW && !sp.cutN && !sp.getProperties().has(IsoFlagType.WindowW)) {
                return "W";
            }
            if (sp.cutN && !sp.cutW && !sp.getProperties().has(IsoFlagType.WindowN)) {
                return "N";
            }
        }
        return "";
    }
}
