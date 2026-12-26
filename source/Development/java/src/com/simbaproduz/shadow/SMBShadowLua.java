package com.simbaproduz.shadow;

import java.util.Locale;
import se.krka.kahlua.integration.annotations.LuaMethod;

public final class SMBShadowLua {
    SMBShadowLua() {
    }

    @LuaMethod(name = "smbShadowParadaNova", global = true)
    public String smbShadowParadaNova() {
        return SMBShadowEstado.falhaParaAvisar();
    }

    @LuaMethod(name = "smbShadowParadaRearmar", global = true)
    public void smbShadowParadaRearmar() {
        SMBShadowEstado.rearmarAviso();
    }

    @LuaMethod(name = "smbShadowMontarProgramas", global = true)
    public boolean smbShadowMontarProgramas() {
        return SMBShadowEntrada.pronta() && SMBShadowGL.pedirMontagem();
    }

    @LuaMethod(name = "smbShadowProgramasPendentes", global = true)
    public boolean smbShadowProgramasPendentes() {
        return SMBShadowProgramas.cargaPendente();
    }

    @LuaMethod(name = "smbShadowEsperarProgramas", global = true)
    public boolean smbShadowEsperarProgramas(boolean multiplayer) {
        return SMBShadowGL.esperarMontagem(multiplayer);
    }

    @LuaMethod(name = "smbShadowFotoVersao", global = true)
    public int smbShadowFotoVersao() {
        return 1;
    }

    @LuaMethod(name = "smbShadowFotoLigar", global = true)
    public boolean smbShadowFotoLigar(boolean ligado) {
        return SMBShadowFoto.ligar(ligado);
    }

    @LuaMethod(name = "smbShadowFotoLigada", global = true)
    public boolean smbShadowFotoLigada() {
        return SMBShadowFoto.ligada();
    }

    @LuaMethod(name = "smbShadowFotoDefinir", global = true)
    public boolean smbShadowFotoDefinir(String id, double valor) {
        return SMBShadowFoto.definir(id, valor);
    }

    @LuaMethod(name = "smbShadowFotoRoda", global = true)
    public boolean smbShadowFotoRoda(String id, double angulo, double intensidade) {
        return SMBShadowFoto.definirRoda(id, angulo, intensidade);
    }

    @LuaMethod(name = "smbShadowFotoLer", global = true)
    public double smbShadowFotoLer(String id) {
        return SMBShadowFoto.ler(id);
    }

    @LuaMethod(name = "smbShadowFotoFaixa", global = true)
    public String smbShadowFotoFaixa(String id) {
        return SMBShadowFoto.faixa(id);
    }

    @LuaMethod(name = "smbShadowFotoIds", global = true)
    public String smbShadowFotoIds() {
        return SMBShadowFoto.ids();
    }

    @LuaMethod(name = "smbShadowFotoComparar", global = true)
    public boolean smbShadowFotoComparar(double modo) {
        return SMBShadowFoto.comparar(modo);
    }

    @LuaMethod(name = "smbShadowFotoCurva", global = true)
    public boolean smbShadowFotoCurva(String canal, String pontos) {
        return SMBShadowFoto.curva(canal, pontos);
    }

    @LuaMethod(name = "smbShadowFotoCurvaLer", global = true)
    public String smbShadowFotoCurvaLer(String canal) {
        return SMBShadowFoto.curvaLer(canal);
    }

    @LuaMethod(name = "smbShadowFotoCurvaAmostras", global = true)
    public String smbShadowFotoCurvaAmostras(String canal) {
        return SMBShadowFoto.curvaAmostras(canal);
    }

    @LuaMethod(name = "smbShadowFotoTabela", global = true)
    public boolean smbShadowFotoTabela(String nome) {
        return nome != null && SMBShadowFoto.tabela(nome);
    }

    @LuaMethod(name = "smbShadowFotoTabelas", global = true)
    public String smbShadowFotoTabelas() {
        return SMBShadowFotoTabela.listar();
    }

    @LuaMethod(name = "smbShadowFotoTabelaNome", global = true)
    public String smbShadowFotoTabelaNome() {
        return SMBShadowFoto.nomeTabela();
    }

    @LuaMethod(name = "smbShadowFotoTabelaErro", global = true)
    public String smbShadowFotoTabelaErro() {
        return SMBShadowFoto.erroTabela();
    }

    @LuaMethod(name = "smbShadowFotoEstado", global = true)
    public String smbShadowFotoEstado() {
        return SMBShadowFoto.estado();
    }

    @LuaMethod(name = "smbShadowFotoCarregar", global = true)
    public String smbShadowFotoCarregar(String texto) {
        return SMBShadowFoto.carregar(texto);
    }

    @LuaMethod(name = "smbShadowFotoDivisao", global = true)
    public boolean smbShadowFotoDivisao(double centro) {
        return SMBShadowFoto.divisao(centro);
    }

    @LuaMethod(name = "smbShadowFotoPadrao", global = true)
    public void smbShadowFotoPadrao() {
        SMBShadowFoto.padrao();
    }

    @LuaMethod(name = "smbShadowFotoStatus", global = true)
    public String smbShadowFotoStatus() {
        return SMBShadowFoto.status();
    }

    @LuaMethod(name = "smbShadowFotoDesenhar", global = true)
    public void smbShadowFotoDesenhar() {
        SMBShadowFoto.enfileirar();
    }

    @LuaMethod(name = "smbShadowConfigure", global = true)
    public boolean smbShadowConfigure(String chave, String valor) {
        if (chave == null || valor == null) {
            return false;
        }
        try {
            switch (chave.toLowerCase(Locale.ROOT)) {
                case "intensidade" -> SMBShadowEstado.intensidade(Double.parseDouble(valor));
                case "intensidadebaixa" -> SMBShadowEstado.intensidadeBaixa(Double.parseDouble(valor));
                case "penumbra" -> SMBShadowEstado.penumbra(Double.parseDouble(valor));
                case "veu" -> SMBShadowEstado.densidadeVeu(Double.parseDouble(valor));
                case "rasteiro" -> SMBShadowEstado.rasteiro(Boolean.parseBoolean(valor) || "1".equals(valor));
                case "rasteiroalturas" -> {
                    String[] e = valor.split(",");
                    SMBShadowEstado.rasteiroAlturas(Double.parseDouble(e[0].trim()), Double.parseDouble(e[1].trim()), Double.parseDouble(e[2].trim()));
                }
                case "fino" -> {
                    String[] e = valor.split(",");
                    SMBShadowEstado.fino(Double.parseDouble(e[0].trim()), Double.parseDouble(e[1].trim()));
                }
                case "ponta" -> {
                    String[] e = valor.split(",");
                    SMBShadowEstado.ponta(Double.parseDouble(e[0].trim()), Double.parseDouble(e[1].trim()), Double.parseDouble(e[2].trim()));
                }
                case "elevacoes" -> {
                    String[] e = valor.split(",");
                    SMBShadowEstado.elevacoes(Double.parseDouble(e[0].trim()), Double.parseDouble(e[1].trim()));
                }
                case "resolucao" -> SMBShadowEstado.resolucaoMapa(Integer.parseInt(valor));
                case "tremor" -> SMBShadowEstado.corrigirTremor(Boolean.parseBoolean(valor));
                case "luzfixa" -> SMBShadowLuz.fixar(valor);
                case "medicao" -> SMBShadowMedidor.ligar(Boolean.parseBoolean(valor));
                case "empe" -> SMBShadowEstado.forcaEmPe(Double.parseDouble(valor));
                case "receber" -> SMBShadowEstado.receber(valor);
                case "recuo" -> SMBShadowEstado.recuo(Double.parseDouble(valor));
                case "ponto" -> SMBShadowEstado.ponto(valor.equalsIgnoreCase("agua") ? SMBShadowEstado.PONTO_AGUA : SMBShadowEstado.PONTO_FIM);
                case "zerar" -> SMBShadowMedidor.zerar();
                case "corpos" -> SMBShadowEstado.corpos(Boolean.parseBoolean(valor));
                case "veiculos" -> SMBShadowEstado.veiculos(Boolean.parseBoolean(valor));
                case "arvores" -> SMBShadowEstado.arvores(Boolean.parseBoolean(valor));
                case "zumbis" -> SMBShadowEstado.zumbisCompletos(!valor.equalsIgnoreCase("corpo"));
                case "corpopixels" -> SMBShadowEstado.corpoPixels(Double.parseDouble(valor));
                case "copapasso" -> SMBShadowEstado.copaPasso(Double.parseDouble(valor));
                case "corposmax" -> SMBShadowEstado.corposMax(Integer.parseInt(valor));
                case "canteiros" -> SMBShadowEstado.canteiros(Boolean.parseBoolean(valor));
                case "copaforcar" -> SMBShadowEstado.copaForcar(Boolean.parseBoolean(valor));
                case "copiacheia" -> SMBShadowEstado.copiaCheia(Boolean.parseBoolean(valor));
                case "copaumalvo" -> SMBShadowEstado.copaUmAlvo(Boolean.parseBoolean(valor));
                case "arvorepe" -> SMBShadowEstado.arvorePe(Boolean.parseBoolean(valor));
                case "solestavel" -> SMBShadowEstado.solEstavel(Boolean.parseBoolean(valor));
                case "solliso" -> SMBShadowEstado.solLiso(Boolean.parseBoolean(valor));
                case "mistura" -> SMBShadowEstado.misturaTempo(Boolean.parseBoolean(valor));
                case "testegather" -> SMBShadowEstado.semGatherTeste(Boolean.parseBoolean(valor));
                case "testefrio" -> SMBShadowEstado.testeFrio(Boolean.parseBoolean(valor));
                case "testevariantes" -> SMBShadowEstado.variantesTeste(Boolean.parseBoolean(valor));
                case "testerecusa" -> SMBShadowEstado.recusaTeste(Boolean.parseBoolean(valor));
                case "testeshader" -> SMBShadowEstado.shaderTeste(Boolean.parseBoolean(valor));
                case "zerarfalha" -> SMBShadowEstado.zerarFalha();
                case "leituratela" -> SMBShadowEstado.leituraTela(Boolean.parseBoolean(valor));
                case "penumbraleve" -> SMBShadowEstado.penumbraLeve(Boolean.parseBoolean(valor));
                case "recorte" -> SMBShadowEstado.recorte(Boolean.parseBoolean(valor));
                case "corposdesenhar" -> SMBShadowEstado.corposDesenhar(Boolean.parseBoolean(valor));
                case "paleta" -> SMBShadowEstado.paletaBloco(valor.equalsIgnoreCase("bloco"));
                case "grossoparcial" -> SMBShadowEstado.grossoParcial(Boolean.parseBoolean(valor));
                case "moitas" -> SMBShadowEstado.moitas(Boolean.parseBoolean(valor));
                case "capim" -> SMBShadowEstado.capim(valor);
                case "capimforca" -> SMBShadowEstado.capimForca(Double.parseDouble(valor));
                case "lua" -> SMBShadowEstado.lua(Boolean.parseBoolean(valor));
                case "luapenumbra" -> SMBShadowEstado.luaPenumbra(Double.parseDouble(valor));
                case "luzessombra" -> SMBShadowEstado.luzesSombra(Integer.parseInt(valor));
                case "luzesforca" -> SMBShadowEstado.luzesForca(Double.parseDouble(valor));
                case "luzesescala" -> SMBShadowEstado.luzesEscala(Double.parseDouble(valor));
                case "luzesqueda" -> SMBShadowEstado.luzesQueda(Double.parseDouble(valor));
                case "luzesresolucao" -> SMBShadowEstado.luzesResolucao(Integer.parseInt(valor));
                case "luzescorposmax" -> SMBShadowEstado.luzesCorposMax(Integer.parseInt(valor));
                case "luzessuave" -> SMBShadowEstado.luzesSuave(!valor.equalsIgnoreCase("dura"));
                case "lanternadono" -> SMBShadowEstado.lanternaDono(Boolean.parseBoolean(valor));
                case "luzessolmax" -> SMBShadowEstado.luzesSolMax(Double.parseDouble(valor));
                case "luztipo" -> SMBShadowLuzes.fixarTipo(valor);
                case "luzesparadas" -> SMBShadowEstado.luzesParadas(Boolean.parseBoolean(valor));
                case "luzesrelevo" -> SMBShadowEstado.luzesRelevo(Boolean.parseBoolean(valor));
                case "luzescopa" -> SMBShadowEstado.luzesCopa(Boolean.parseBoolean(valor));
                case "luzesvegetacao" -> SMBShadowEstado.luzesVegetacao(Boolean.parseBoolean(valor));
                case "luzescercas" -> SMBShadowEstado.luzesCercas(Boolean.parseBoolean(valor));
                case "luzestelas" -> SMBShadowEstado.luzesTelas(Boolean.parseBoolean(valor));
                case "luzestelastocha" -> SMBShadowEstado.luzesTelasTocha(Boolean.parseBoolean(valor));
                case "luzescache" -> SMBShadowEstado.luzesCache(Boolean.parseBoolean(valor));
                case "helicoptero" -> SMBShadowEstado.helicoptero(Boolean.parseBoolean(valor));
                case "helicopteroaltura" -> SMBShadowEstado.helicopteroAltura(Double.parseDouble(valor));
                case "helicopterofixo" -> SMBShadowHeli.fixar(valor);
                case "helicopterogravar" -> SMBShadowHeli.gravar(Boolean.parseBoolean(valor));
                case "helicopterovoo" -> SMBShadowEstado.helicopteroVoo(valor);
                case "helicopteromira" -> SMBShadowEstado.helicopteroMira(valor);
                case "helicopterorotor" -> SMBShadowEstado.helicopteroRotor(Double.parseDouble(valor));
                case "soljanela" -> SMBShadowEstado.solJanela(Boolean.parseBoolean(valor));
                case "luarjanela" -> SMBShadowEstado.luarJanela(Boolean.parseBoolean(valor));
                case "soljanelabranco" -> SMBShadowEstado.janelaBranco(Double.parseDouble(valor));
                case "soljanelamacia" -> SMBShadowEstado.janelaMacia(Double.parseDouble(valor));
                case "paredeincidencia" -> SMBShadowEstado.paredeIncidencia(Double.parseDouble(valor));
                case "manchaveiculo" -> SMBShadowEstado.manchaVeiculo(Boolean.parseBoolean(valor));
                case "manchadesenhada" -> SMBShadowEstado.manchaDesenhada(Boolean.parseBoolean(valor));
                case "luzesexcluirveiculo" -> SMBShadowEstado.luzesExcluirVeiculo(Boolean.parseBoolean(valor));
                case "paredeplano" -> SMBShadowEstado.paredePlano(Boolean.parseBoolean(valor));
                case "parada" -> SMBShadowEstado.paradaNova(!valor.equalsIgnoreCase("antiga"));
                case "helicopteroforca" -> SMBShadowEstado.helicopteroForca(Double.parseDouble(valor));
                case "helicopteroborda" -> SMBShadowEstado.helicopteroBorda(Double.parseDouble(valor));
                default -> {
                    return false;
                }
            }
            return true;
        } catch (RuntimeException erro) {
            return false;
        }
    }

    @LuaMethod(name = "smbShadowGetStatus", global = true)
    public String smbShadowGetStatus() {
        return SMBShadowEstado.status();
    }

    @LuaMethod(name = "smbShadowLerTela", global = true)
    public boolean smbShadowLerTela(String pontos) {
        try {
            return SMBShadowLeitura.pedir(pontos);
        } catch (RuntimeException erro) {
            return false;
        }
    }

    @LuaMethod(name = "smbShadowLeituraTela", global = true)
    public String smbShadowLeituraTela() {
        return SMBShadowLeitura.resposta();
    }

    @LuaMethod(name = "smbShadowLuzesDiag", global = true)
    public String smbShadowLuzesDiag(double x, double y, double z, double raio) {
        try {
            return SMBShadowLuzes.diagnostico((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z), (int) Math.max(1, Math.min(30, raio)));
        } catch (RuntimeException erro) {
            return "erro:" + erro.getClass().getSimpleName();
        }
    }

    @LuaMethod(name = "smbShadowSemSombra", global = true)
    public String smbShadowSemSombra(String prefixos) {
        try {
            return SMBShadowMundo.semSombra(prefixos);
        } catch (RuntimeException erro) {
            return "erro:" + erro.getClass().getSimpleName();
        }
    }

    @LuaMethod(name = "smbShadowObjetoEm", global = true)
    public String smbShadowObjetoEm(double x, double y, double z) {
        try {
            return SMBShadowMundo.objetoEm((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        } catch (RuntimeException erro) {
            return "erro:" + erro.getClass().getSimpleName();
        }
    }

    @LuaMethod(name = "smbShadowDebug", global = true)
    public boolean smbShadowDebug(String modo) {
        if (modo == null) {
            return false;
        }
        switch (modo.toLowerCase(Locale.ROOT)) {
            case "nenhum", "sombra" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_SOMBRA);
            case "grade" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_GRADE);
            case "profundidade" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_PROFUNDIDADE);
            case "mapa" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_MAPA);
            case "mascara" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_MASCARA);
            case "luzes" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_LUZES);
            case "caminho" -> SMBShadowEstado.modo(SMBShadowEstado.MODO_CAMINHO);
            case "medir" -> SMBShadowEstado.pedirMedida();
            default -> {
                return false;
            }
        }
        return true;
    }
}
