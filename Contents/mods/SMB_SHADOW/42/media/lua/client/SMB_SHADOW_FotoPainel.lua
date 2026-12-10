--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "PZAPI/ModOptions"
require "ISUI/ISCollapsableWindow"
require "ISUI/ISLabel"
require "ISUI/ISComboBox"
require "ISUI/ISTextEntryBox"
require "SMB_SHADOW_FotoCurva"
require "SMB_SHADOW_FotoPerfis"
require "ISUI/ISTabPanel"
require "SMB_SHADOW_FotoRoda"
require "RadioCom/ISUIRadio/ISSliderPanel"

local PREFIXO = "UI_SMB_SHADOW_Foto_" -- chaves de texto das ferramentas de fotografia
local GRUPOS = { -- controles das abas com a mesma estrutura de linhas
    luz = { texto = "Luz", ajustes = { "exposure", "contrast", "pivot", "highlights", "shadows", "whites", "blacks" } },
    cor = { texto = "Cor", ajustes = { "temperature", "tint", "saturation", "vibrance" } },
    efeitos = { texto = "Efeitos", ajustes = { "vignette", "vignette_size", "vignette_soft", "grain", "grain_size" },
        secoes = { vignette = "EfeitosVinheta", grain = "EfeitosGrao" } }
}
local FAIXAS_HSL = { -- nomes e ordem das oito faixas de cor
    {"red", "Vermelho"}, {"orange", "Laranja"}, {"yellow", "Amarelo"}, {"green", "Verde"},
    {"cyan", "Ciano"}, {"blue", "Azul"}, {"purple", "Roxo"}, {"magenta", "Magenta"}
}
local TONALIZACAO = { "split_shadow_h", "split_shadow_s", "split_high_h", "split_high_s", "split_balance", "fade", "dither" } -- controles do estilo
local ZONAS = { -- zonas e ordem das rodas na tela
    { id = "lift", texto = "RodaSombras" },
    { id = "gamma", texto = "RodaMeios" },
    { id = "gain", texto = "RodaRealces" }
}
local CONTROLES = { -- apresentação dos controles e unidades
    exposure = { texto = "Exposicao", formato = "%+.2f EV", escala = 1 },
    contrast = { texto = "Contraste" },
    pivot = { texto = "Pivo", formato = "%.0f%%" },
    highlights = { texto = "Realces" },
    shadows = { texto = "Sombras" },
    whites = { texto = "Brancos" },
    blacks = { texto = "Pretos" },
    temperature = { texto = "Temperatura" },
    tint = { texto = "Matiz" },
    saturation = { texto = "Saturacao" },
    vibrance = { texto = "Vibracao" },
    vignette = { texto = "AreaEscurecida", formato = "%.0f%%" },
    vignette_size = { texto = "VinhetaTamanho", formato = "%.0f%%" },
    vignette_soft = { texto = "VinhetaSuavidade", formato = "%.0f%%" },
    grain = { texto = "GraoForca", formato = "%.0f%%" },
    grain_size = { texto = "GraoTamanho", formato = "%.0f px", escala = 1 },
    divisao = { texto = "DivisaoPosicao", formato = "%.0f%%", interface = true },
    split_shadow_h = { texto = "EstiloSombraH", formato = "%.0f %s", escala = 1, graus = true },
    split_shadow_s = { texto = "EstiloSombraS", formato = "%.0f%%" },
    split_high_h = { texto = "EstiloRealceH", formato = "%.0f %s", escala = 1, graus = true },
    split_high_s = { texto = "EstiloRealceS", formato = "%.0f%%" },
    split_balance = { texto = "EstiloEquilibrio" },
    fade = { texto = "EstiloDesbotado", formato = "%.0f%%" },
    dither = { texto = "EstiloPontilhado", binario = true },
    lut_amount = { texto = "TabelaIntensidade", formato = "%.0f%%" }
}
for _, faixa in ipairs(FAIXAS_HSL) do
    CONTROLES["hsl_" .. faixa[1] .. "_h"] = { texto = "HslMatiz", formato = "%+.0f %s", escala = 60, graus = true }
    CONTROLES["hsl_" .. faixa[1] .. "_s"] = { texto = "HslSaturacao" }
    CONTROLES["hsl_" .. faixa[1] .. "_l"] = { texto = "HslLuminosidade" }
end
local ORDEM_LEGADA = { "exposure", "contrast", "temperature", "saturation" } -- ordem preservada na aba Mods
local ARQUIVO_ATIVO = "SMB_SHADOW_Foto/ativo.txt" -- ajustes locais que existem apenas no painel
local Opcoes = nil -- registro compartilhado com a aba Mods
local Instancia = nil -- janela reaproveitada dentro da mesma partida
local Disponivel = false -- ponte pronta dentro de uma partida
local Comparando = false -- original selecionado pelo botão do painel
local Dividindo = false -- comparação lado a lado
local PosicaoDivisao = 0.5 -- posição da divisão dentro da imagem
local Segurando = false -- original solicitado pelo atalho de comparação
local TeclaComparar = 0 -- atalho de comparação aplicado nas opções
local Ligada = false -- escolha local que acompanha o estado da fotografia
local AlterouArquivo = false -- há alteração nos ajustes exclusivos do painel
local Faixas = {} -- limites da ponte por identificador
local Ativo = {} -- valores locais dos ajustes exclusivos do painel

local Janela = ISCollapsableWindow:derive("SMBShadowFotoJanela") -- interface sobre o jogo
local Deslizante = ISSliderPanel:derive("SMBShadowFotoDeslizante") -- grava o valor final na soltura

SMBShadowFotoPainel = {}

local function smbAtualizarAtivo()
    for id in pairs(Ativo) do
        Ativo[id] = smbShadowFotoLer(id)
    end
end

local function smbValoresLegados()
    local valores = {}
    for _, linha in ipairs(PZAPI.ModOptions.OtherOptions) do
        for id, valor in string.gmatch(linha, "slider|SMB_SHADOW|foto_([a-z]+)|([%d.eE+-]+)") do
            valores[id] = tonumber(valor)
        end
        local ligada = string.match(linha, "tickbox|SMB_SHADOW|foto_ligada|(true)")
        local desligada = string.match(linha, "tickbox|SMB_SHADOW|foto_ligada|(false)")
        if ligada or desligada then
            valores.ligada = ligada ~= nil
        end
    end
    return valores
end

local function smbLerArquivo()
    local dados = SMBShadowFotoPerfis.smbLer(ARQUIVO_ATIVO)
    local versao = dados and tonumber(string.match(dados, "^versao=([12])"))
    local ligada = dados and string.match(dados, "\nfoto_ligada=([a-z]+)")
    local migrou = versao == 2 and (ligada == "true" or ligada == "false")
    local erro = ""
    if dados then
        dados = string.gsub(dados, "\nfoto_ligada=[^\n]*", "")
        erro = smbShadowFotoCarregar(dados)
        if erro == "tabela" then
            dados = string.gsub("\n" .. dados, "\ntabela=[^\n]*", "\ntabela="):sub(2)
            erro = smbShadowFotoCarregar(dados)
        end
        if erro ~= "" then
            print("[SMB SHADOW FOTO] ajustes não carregados: " .. erro)
        end
    end
    local legados = smbValoresLegados()
    if migrou then
        Ligada = ligada == "true"
    else
        Ligada = legados.ligada == true
    end
    if not dados or versao == 1 or (versao == 2 and not migrou) then
        for _, id in ipairs(ORDEM_LEGADA) do
            if legados[id] ~= nil then
                smbShadowFotoDefinir(id, legados[id])
            end
        end
    end
    smbAtualizarAtivo()
    return erro == "" and ((versao == 1) or (versao == 2 and not migrou)
        or (not dados and (legados.ligada ~= nil or legados.exposure ~= nil or legados.contrast ~= nil
            or legados.temperature ~= nil or legados.saturation ~= nil)))
end

local function smbSalvarArquivo()
    return SMBShadowFotoPerfis.smbGravar(ARQUIVO_ATIVO,
        smbShadowFotoEstado() .. "\nfoto_ligada=" .. tostring(Ligada) .. "\n")
end

local function smbSalvar()
    if AlterouArquivo then
        local ok, salvo = pcall(smbSalvarArquivo)
        if ok and salvo then
            AlterouArquivo = false
        else
            print("[SMB SHADOW FOTO] falha ao gravar " .. ARQUIVO_ATIVO)
        end
    end
end

function Deslizante:initialise()
    self.onMouseDoubleClick = Deslizante.onMouseDoubleClick
    ISSliderPanel.initialise(self)
end

function Deslizante:onMouseDown(x, y)
    ISSliderPanel.onMouseDown(self, x, y)
    if self.dragInside then
        self:setCapture(true)
    end
    return true
end

function Deslizante:onMouseUp(x, y)
    self:setCapture(false)
    ISSliderPanel.onMouseUp(self, x, y)
    smbSalvar()
    return true
end

function Deslizante:onMouseDoubleClick(x, y)
    if not self:getIsVisible() or self.disabled then
        return
    end
    self:setCurrentValue(self.neutro, false)
    return self:onMouseUp(x, y)
end

function Deslizante:onMouseUpOutside(x, y)
    if self.dragInside then
        self:setCapture(false)
    end
    ISSliderPanel.onMouseUpOutside(self, x, y)
    smbSalvar()
end

function Deslizante:update()
    ISSliderPanel.update(self)
    if self.dragInside then
        if not isMouseButtonDown(0) then
            self:onMouseUpOutside(0, 0)
        elseif self:getIsVisible() and self:getMouseX() ~= self.ultimoX then
            self.ultimoX = self:getMouseX()
            ISSliderPanel.onMouseMove(self, 0, 0)
        end
    else
        self.ultimoX = nil
    end
end

local function smbDisponivel()
    return type(smbShadowFotoVersao) == "function" and smbShadowFotoVersao() == 1
        and type(smbShadowFotoFaixa) == "function" and type(smbShadowFotoEstado) == "function"
end

local function smbAplicarComparacao()
    smbShadowFotoComparar((Comparando or Segurando) and 1 or (Dividindo and 2 or 0))
end

local function smbTextoValor(controle, valor)
    if controle.binario then
        return getText(PREFIXO .. (valor == 1 and "ValorLigado" or "ValorDesligado"))
    end
    if controle.graus then
        return string.format(controle.formato, valor * controle.escala, getText(PREFIXO .. "RodaUnidadeAngulo"))
    end
    return string.format(controle.formato or "%+.0f%%", valor * (controle.escala or 100))
end

function Janela:smbAtualizarBotoes()
    local ligada = smbShadowFotoLigada()
    self.botaoLigar:setTitle(getText(PREFIXO .. (ligada and "Desativar" or "Ativar")))
    self.botaoComparar:setTitle(getText(PREFIXO .. (Comparando and "VerAjustes" or "VerOriginal")))
    self.botaoComparar:setEnable(ligada)
    if self.botaoDividir then
        self.botaoDividir:setTitle(getText(PREFIXO .. (Dividindo and "DivisaoFechar" or "DivisaoAbrir")))
        self.botaoDividir:setEnable(ligada)
    end
end

function Janela:smbAtualizarControles()
    for id, slider in pairs(self.controles) do
        local valor = id == "divisao" and PosicaoDivisao or smbShadowFotoLer(id)
        slider:setCurrentValue(valor, true)
        self.valores[id]:setName(smbTextoValor(CONTROLES[id] or {}, slider:getCurrentValue()))
    end
    for id, roda in pairs(self.rodas) do
        roda:smbValor(smbShadowFotoLer(id .. "_h"), smbShadowFotoLer(id .. "_s"))
        self:smbAtualizarLeituraRoda(id)
    end
    if self.curva then
        self.curva:smbLer(self.curva.canal)
    end
    if self.tabelas then
        self:smbAtualizarTabelas()
    end
    self:smbAtualizarBotoes()
end

function Janela:smbLigar()
    local ligada = not smbShadowFotoLigada()
    if smbShadowFotoLigar(ligada) then
        Ligada = ligada
        Comparando = false
        Dividindo = false
        smbAplicarComparacao()
        self:smbAtualizarBotoes()
        AlterouArquivo = true
        smbSalvar()
    end
end

function Janela:smbComparar()
    if smbShadowFotoLigada() then
        Comparando = not Comparando
        smbAplicarComparacao()
        self:smbAtualizarBotoes()
    end
end

function Janela:smbDividir()
    if smbShadowFotoLigada() then
        Dividindo = not Dividindo
        Comparando = false
        smbShadowFotoDivisao(PosicaoDivisao)
        smbAplicarComparacao()
        self:smbAtualizarBotoes()
    end
end

function Janela:smbPadrao()
    smbShadowFotoPadrao()
    smbAtualizarAtivo()
    self:smbAtualizarControles()
    AlterouArquivo = true
    smbSalvar()
end

function Janela:smbAlterar(valor, slider)
    local id = slider.ajuste
    local controle = CONTROLES[id]
    if id == "divisao" then
        if smbShadowFotoDivisao(valor) then
            PosicaoDivisao = valor
            self.valores[id]:setName(string.format("%.0f%%", valor * 100))
        end
        return
    end
    if Ativo[id] == valor then
        return
    end
    if smbShadowFotoDefinir(id, valor) then
        self.valores[id]:setName(smbTextoValor(controle or {}, valor))
        Ativo[id] = valor
        AlterouArquivo = true
    end
end

function Janela:close()
    if self.curva then
        self.curva:smbSoltar()
    end
    for _, roda in pairs(self.rodas) do
        roda:smbSoltar()
    end
    for _, slider in pairs(self.controles) do
        if slider.dragInside then
            slider:onMouseUpOutside(0, 0)
        end
    end
    if (Comparando or Dividindo) and Disponivel then
        Comparando = false
        Dividindo = false
        smbAplicarComparacao()
    end
    smbSalvar()
    ISCollapsableWindow.close(self)
end

function Janela:smbCriarBotao(x, y, largura, altura, texto, acao)
    local botao = ISButton:new(x, y, largura, altura, getText(PREFIXO .. texto), self, acao)
    botao:initialise()
    self:addChild(botao)
    return botao
end

function Janela:smbCriarLinha(pagina, y, fonte, textoAltura, id, labelLargura, valorLargura, faixaCustom)
    local controle = CONTROLES[id]
    local faixa = faixaCustom or Faixas[id]
    local margem = 12
    local largura = pagina:getWidth()
    local label = ISLabel:new(margem, y, textoAltura, getText(PREFIXO .. controle.texto), 1, 1, 1, 1, fonte, true)
    label:initialise()
    label.tooltip = getText(PREFIXO .. controle.texto .. "_Dica") .. "\n" .. getText(PREFIXO .. "SliderPadrao_Dica")
    pagina:addChild(label)

    local valor = ISLabel:new(largura - margem, y, textoAltura, "", 0.8, 0.8, 0.8, 1, fonte, false)
    valor:initialise()
    pagina:addChild(valor)
    self.valores[id] = valor

    local sliderX = margem + labelLargura + 12
    local sliderDireita = largura - margem - valorLargura - 10
    local slider = Deslizante:new(sliderX, y, sliderDireita - sliderX, textoAltura, self, self.smbAlterar)
    slider.ajuste = id
    slider.neutro = faixa.neutro
    slider:setValues(faixa.minimo, faixa.maximo, faixa.passo, faixa.passo, true)
    slider:setCurrentValue(faixa.neutro, true)
    slider:initialise()
    pagina:addChild(slider)
    self.controles[id] = slider
end

local function smbTextoLeituraRoda(angulo, intensidade)
    return string.format("%.0f %s  %.0f%%", angulo, getText(PREFIXO .. "RodaUnidadeAngulo"), intensidade * 100)
end

function Janela:smbAtualizarLeituraRoda(id)
    local roda = self.rodas[id]
    self.leiturasRoda[id]:setName(smbTextoLeituraRoda(roda.angulo, roda.intensidade))
end

function Janela:smbMudarRoda(id, angulo, intensidade)
    if smbShadowFotoRoda(id, angulo, intensidade) then
        Ativo[id .. "_h"] = angulo
        Ativo[id .. "_s"] = intensidade
        self.rodas[id]:smbValor(angulo, intensidade)
        self:smbAtualizarLeituraRoda(id)
        AlterouArquivo = true
    end
end

function Janela:smbZerarRoda(botao)
    local id = botao.zona
    local luma = id .. "_l"
    self:smbMudarRoda(id, Faixas[id .. "_h"].neutro, Faixas[id .. "_s"].neutro)
    self.controles[luma]:setCurrentValue(Faixas[luma].neutro)
    smbSalvar()
end

local function smbRotuloCentrado(painel, centro, y, altura, texto, fonte, dica)
    local label = ISLabel:new(centro, y, altura, texto, 1, 1, 1, 1, fonte, true)
    label.center = true
    label.tooltip = dica
    label:initialise()
    painel:addChild(label)
    return label
end

function Janela:smbCriarRodas(abas, largura, altura, fonte, textoAltura, lado)
    local pagina = ISPanel:new(0, 0, largura, altura)
    pagina:initialise()
    pagina:noBackground()
    abas:addView(getText(PREFIXO .. "Rodas"), pagina)
    local coluna = math.floor(largura / #ZONAS)
    local margem = 8
    for indice, zona in ipairs(ZONAS) do
        local id = zona.id
        local centro = (indice - 0.5) * coluna
        local y = 8
        smbRotuloCentrado(pagina, centro, y, textoAltura, getText(PREFIXO .. zona.texto), fonte,
            getText(PREFIXO .. zona.texto .. "_Dica"))
        y = y + textoAltura + 4
        local roda = SMBShadowFotoRoda:new(centro - lado / 2, y, lado, self, id,
            Faixas[id .. "_h"], Faixas[id .. "_s"], self.smbMudarRoda, smbSalvar)
        roda:initialise()
        pagina:addChild(roda)
        self.rodas[id] = roda

        y = y + lado + 2
        self.leiturasRoda[id] = smbRotuloCentrado(pagina, centro, y, textoAltura, "", fonte,
            getText(PREFIXO .. "RodaCor_Dica"))
        y = y + textoAltura + 5
        local x = (indice - 1) * coluna + margem
        local luma = id .. "_l"
        local faixa = Faixas[luma]
        local label = ISLabel:new(x, y, textoAltura, getText(PREFIXO .. "RodaLuma"), 1, 1, 1, 1, fonte, true)
        label:initialise()
        label.tooltip = getText(PREFIXO .. "RodaLuma_Dica") .. "\n" .. getText(PREFIXO .. "SliderPadrao_Dica")
        pagina:addChild(label)
        local valor = ISLabel:new(x + coluna - margem * 2, y, textoAltura, "", 0.8, 0.8, 0.8, 1, fonte, false)
        valor:initialise()
        pagina:addChild(valor)
        self.valores[luma] = valor

        y = y + textoAltura + 4
        local slider = Deslizante:new(x + 3, y, coluna - margem * 2 - 6, textoAltura, self, self.smbAlterar)
        slider.ajuste = luma
        slider.neutro = faixa.neutro
        slider:setValues(faixa.minimo, faixa.maximo, faixa.passo, faixa.passo, true)
        slider:setCurrentValue(faixa.neutro, true)
        slider:initialise()
        pagina:addChild(slider)
        self.controles[luma] = slider

        y = y + textoAltura + 7
        local botao = ISButton:new(x, y, coluna - margem * 2, textoAltura + 6,
            getText(PREFIXO .. "RodaZerar"), self, self.smbZerarRoda)
        botao.zona = id
        botao:initialise()
        pagina:addChild(botao)
        self.botoesRoda[id] = botao
    end
end

function Janela:smbPagina(abas, largura, altura, titulo)
    local pagina = ISPanel:new(0, 0, largura, altura)
    pagina:initialise()
    pagina:noBackground()
    abas:addView(getText(PREFIXO .. titulo), pagina)
    return pagina
end

local function smbTexto(pagina, x, y, altura, texto)
    local label = ISLabel:new(x, y, altura, texto, 0.9, 0.9, 0.9, 1, UIFont.Small, true)
    label:initialise()
    pagina:addChild(label)
    return label
end

local function smbBotao(pagina, x, y, largura, altura, texto, alvo, acao)
    local botao = ISButton:new(x, y, largura, altura, getText(PREFIXO .. texto), alvo, acao)
    botao:initialise()
    pagina:addChild(botao)
    return botao
end

local function smbSeletor(pagina, x, y, largura, altura, alvo, acao)
    local seletor = ISComboBox:new(x, y, largura, altura, alvo, acao)
    seletor:initialise()
    pagina:addChild(seletor)
    return seletor
end

local function smbSalvarCurva()
    AlterouArquivo = true
    smbSalvar()
end

function Janela:smbCanalCurva(seletor)
    self.curva:smbSoltar()
    self.curva:smbLer(seletor:getOptionData(seletor.selected))
end

function Janela:smbZerarCurva()
    self.curva:smbSoltar()
    if smbShadowFotoCurva(self.curva.canal, "") then
        self.curva:smbLer(self.curva.canal)
        smbSalvarCurva()
    end
end

function Janela:smbCriarCurvas(abas, largura, altura, h)
    local pagina = self:smbPagina(abas, largura, altura, "Curvas")
    local base = 12
    local seletor = smbSeletor(pagina, base, base, 125, h + 7, self, self.smbCanalCurva)
    for _, item in ipairs({{"m", "CurvaMestra"}, {"r", "Vermelho"}, {"g", "Verde"}, {"b", "Azul"}}) do
        seletor:addOptionWithData(getText(PREFIXO .. item[2]), item[1])
    end
    self.canaisCurva = seletor
    self.botaoCurvaNeutra = smbBotao(pagina, largura - 158, base, 146, h + 7, "CurvaZerar", self, self.smbZerarCurva)
    local y = base + h + 14
    self.curva = SMBShadowFotoCurvaEditor:new(base, y, largura - base * 2, altura - y - h - 14, smbSalvarCurva)
    self.curva:initialise()
    pagina:addChild(self.curva)
    self.curva:smbLer("m")
    smbTexto(pagina, base, altura - h - 8, h, getText(PREFIXO .. "CurvaDica"))
end

function Janela:smbTrocarFaixa(seletor)
    local cor = seletor:getOptionData(seletor.selected)
    for id, widget in pairs(self.faixasHsl) do
        widget:setVisible(id == cor)
    end
end

function Janela:smbCriarHsl(abas, largura, altura, fonte, h, valorLargura)
    local pagina = self:smbPagina(abas, largura, altura, "Hsl")
    local seletor = smbSeletor(pagina, 12, 12, 170, h + 7, self, self.smbTrocarFaixa)
    self.faixaHsl = seletor
    self.faixasHsl = {}
    local label = getTextManager():MeasureStringX(fonte, getText(PREFIXO .. "HslLuminosidade"))
    for _, faixa in ipairs(FAIXAS_HSL) do
        local id = faixa[1]
        seletor:addOptionWithData(getText(PREFIXO .. faixa[2]), id)
        local linhas = ISPanel:new(0, h + 31, largura, altura - h - 31)
        linhas:initialise()
        linhas:noBackground()
        pagina:addChild(linhas)
        self.faixasHsl[id] = linhas
        for i, eixo in ipairs({"_h", "_s", "_l"}) do
            self:smbCriarLinha(linhas, 12 + (i - 1) * (h + 14), fonte, h, "hsl_" .. id .. eixo, label, valorLargura)
        end
    end
    self:smbTrocarFaixa(seletor)
end

function Janela:smbCriarEstilo(abas, largura, altura, fonte, h, valorLargura)
    local pagina = self:smbPagina(abas, largura, altura, "Estilo")
    local maximo = 0
    for _, id in ipairs(TONALIZACAO) do
        maximo = math.max(maximo, getTextManager():MeasureStringX(fonte, getText(PREFIXO .. CONTROLES[id].texto)))
    end
    for i, id in ipairs(TONALIZACAO) do
        self:smbCriarLinha(pagina, 12 + (i - 1) * (h + 12), fonte, h, id, maximo, valorLargura)
    end
end

function Janela:smbAtualizarTabelas()
    local seletor = self.tabelas
    seletor:clear()
    seletor:addOptionWithData(getText(PREFIXO .. "TabelaNenhuma"), "")
    seletor:setSelected(1)
    local atual = smbShadowFotoTabelaNome()
    for nome in string.gmatch(smbShadowFotoTabelas(), "[^;]+") do
        seletor:addOptionWithData(nome, nome)
    end
    seletor:setSelectedData(atual)
end

function Janela:smbSelecionarTabela(seletor)
    local nome = seletor:getOptionData(seletor.selected)
    if nome ~= nil and smbShadowFotoTabela(nome) then
        self.tabelaAviso:setName("")
        AlterouArquivo = true
        smbSalvar()
    else
        local erro = smbShadowFotoTabelaErro()
        local chave = ({ dominio = "TabelaDominio", ausente = "TabelaAusente", tamanho = "TabelaTamanho" })[erro]
        self.tabelaAviso:setName(getText(PREFIXO .. (chave or "TabelaFormato")))
        seletor:setSelectedData(smbShadowFotoTabelaNome())
    end
end

function Janela:smbCriarTabela(abas, largura, altura, fonte, h, valorLargura)
    local pagina = self:smbPagina(abas, largura, altura, "Tabela")
    smbTexto(pagina, 12, 12, h, getText(PREFIXO .. "TabelaPasta"))
    self.tabelas = smbSeletor(pagina, 12, 18 + h, largura - 132, h + 7, self, self.smbSelecionarTabela)
    self.botaoTabelaBuscar = smbBotao(pagina, largura - 112, 18 + h, 100, h + 7, "TabelaBuscar",
        self, self.smbAtualizarTabelas)
    self.tabelaAviso = smbTexto(pagina, 12, 40 + 2 * h, h, "")
    local label = getTextManager():MeasureStringX(fonte, getText(PREFIXO .. "TabelaIntensidade"))
    self:smbCriarLinha(pagina, 46 + 3 * h, fonte, h, "lut_amount", label, valorLargura)
    smbTexto(pagina, 12, 58 + 4 * h, h, getText(PREFIXO .. "TabelaEspaco"))
    smbTexto(pagina, 12, 65 + 5 * h, h, getText(PREFIXO .. "TabelaFiltro"))
    smbTexto(pagina, 12, 72 + 6 * h, h, getText(PREFIXO .. "TabelaCompartilhar"))
end

function Janela:smbAtualizarPerfis(nome)
    local seletor = self.perfis
    seletor:clear()
    seletor:setSelected(1)
    for _, perfil in ipairs(SMBShadowFotoPerfis.exemplos) do
        seletor:addOptionWithData(getText(PREFIXO .. perfil.texto), perfil)
    end
    for _, localNome in ipairs(SMBShadowFotoPerfis.smbNomes()) do
        seletor:addOptionWithData(localNome, { nome = localNome })
        if nome == localNome then
            seletor:setSelected(seletor:getOptionCount())
        end
    end
end

function Janela:smbPerfilAviso(chave)
    self.perfilAviso:setName(getText(PREFIXO .. (chave == "" and "PerfilPronto" or chave)))
end

function Janela:smbCarregarPerfil()
    local perfil = self.perfis:getOptionData(self.perfis.selected)
    local dados = SMBShadowFotoPerfis.smbDados(perfil)
    if not dados or dados == "" or smbShadowFotoCarregar(dados) ~= "" then
        self:smbPerfilAviso("PerfilFalha")
        return
    end
    smbAtualizarAtivo()
    AlterouArquivo = true
    self:smbAtualizarControles()
    smbSalvar()
    self:smbPerfilAviso("")
end

function Janela:smbExportarPerfil()
    local perfil = self.perfis:getOptionData(self.perfis.selected)
    local ok, erro = pcall(SMBShadowFotoPerfis.smbExportar, perfil)
    if not ok then
        erro = "PerfilFalha"
    elseif erro == "" then
        erro = "PerfilExportado"
    end
    self:smbPerfilAviso(erro)
end

function Janela:smbEditarPerfil(botao)
    local perfil = self.perfis:getOptionData(self.perfis.selected)
    local nome = self.nomePerfil:getText()
    local estado = nil
    if botao.acao == "salvar" then
        estado = smbShadowFotoEstado()
    elseif botao.acao == "importar_texto" then
        estado = Clipboard.getClipboard()
    end
    local ok, erro = pcall(SMBShadowFotoPerfis.smbMudar, botao.acao, perfil, nome, estado)
    if not ok then
        erro = "PerfilFalha"
    end
    self:smbPerfilAviso(erro)
    if erro == "" then
        self:smbAtualizarPerfis(nome)
        self.nomePerfil:setText("")
    end
end

function Janela:smbCriarPerfis(abas, largura, altura, fonte, h, valorLargura)
    local pagina = self:smbPagina(abas, largura, altura, "Perfis")
    local botaoH = h + 7
    self.perfis = smbSeletor(pagina, 12, 12, largura - 132, botaoH, self)
    self.botaoPerfilCarregar = smbBotao(pagina, largura - 112, 12, 100, botaoH, "PerfilCarregar",
        self, self.smbCarregarPerfil)
    self.nomePerfil = ISTextEntryBox:new("", 12, 21 + botaoH, largura - 24, botaoH)
    self.nomePerfil:initialise()
    pagina:addChild(self.nomePerfil)
    self.nomePerfil:setMaxTextLength(32)
    self.nomePerfil:setTooltip(getText(PREFIXO .. "PerfilNomeDica"))

    local w = math.floor((largura - 39) / 4)
    self.botoesPerfil = {}
    for i, botao in ipairs({{"salvar", "PerfilSalvar"}, {"duplicar", "PerfilDuplicar"},
        {"renomear", "PerfilRenomear"}, {"apagar", "PerfilApagar"}}) do
        local item = smbBotao(pagina, 12 + (i - 1) * (w + 5), 28 + 2 * botaoH, w, botaoH, botao[2],
            self, self.smbEditarPerfil)
        item.acao = botao[1]
        self.botoesPerfil[botao[1]] = item
    end

    local larguraTransferencia = math.floor((largura - 34) / 3)
    local y = 35 + 3 * botaoH
    local exportar = smbBotao(pagina, 12, y, larguraTransferencia, botaoH, "PerfilExportar", self, self.smbExportarPerfil)
    exportar:setTooltip(getText(PREFIXO .. "PerfilExportarDica"))
    self.botoesPerfil.exportar = exportar
    self.botaoPerfilImportarTexto = smbBotao(pagina, 17 + larguraTransferencia, y, larguraTransferencia,
        botaoH, "PerfilImportarTexto", self, self.smbEditarPerfil)
    self.botaoPerfilImportarTexto.acao = "importar_texto"
    self.botaoPerfilImportarTexto:setTooltip(getText(PREFIXO .. "PerfilImportarTextoDica"))
    self.botaoPerfilImportar = smbBotao(pagina, 22 + 2 * larguraTransferencia, y, larguraTransferencia,
        botaoH, "PerfilImportarArquivo", self, self.smbEditarPerfil)
    self.botaoPerfilImportar.acao = "importar"
    self.botaoPerfilImportar:setTooltip(getText(PREFIXO .. "PerfilImportarArquivoDica") .. "\n"
        .. SMBShadowFotoPerfis.smbPastaCompartilhada())
    y = y + botaoH + 7
    self.perfilAviso = smbTexto(pagina, 12, y, h, getText(PREFIXO .. "PerfilNomeDica"))
    y = y + h + 8
    self.botaoDividir = smbBotao(pagina, 12, y, 155, botaoH, "DivisaoAbrir", self, self.smbDividir)
    local rotulo = getTextManager():MeasureStringX(fonte, getText(PREFIXO .. "DivisaoPosicao"))
    self:smbCriarLinha(pagina, y + botaoH + 6, fonte, h, "divisao", rotulo, valorLargura,
        { minimo = 0, maximo = 1, passo = 0.01, neutro = 0.50 })
    self:smbAtualizarPerfis()
end

function Janela:smbCriarGrupo(grupo, largura, altura, fonte, h, larguraRotulo, larguraValor)
    local pagina = self:smbPagina(self.abas, largura, altura, grupo.texto)
    local y = 12
    for _, id in ipairs(grupo.ajustes) do
        if Faixas[id] then
            local titulo = grupo.secoes and grupo.secoes[id]
            if titulo then
                local label = ISLabel:new(12, y, h, getText(PREFIXO .. titulo), 0.8, 0.8, 0.8, 1, fonte, true)
                label:initialise()
                pagina:addChild(label)
                y = y + h + 12
            end
            self:smbCriarLinha(pagina, y, fonte, h, id, larguraRotulo, larguraValor)
            y = y + h + 12
        end
    end
end

function Janela:createChildren()
    ISCollapsableWindow.createChildren(self)
    local fonte = UIFont.Small
    local textos = getTextManager()
    local textoAltura = textos:getFontHeight(fonte)
    local botaoAltura = textoAltura + 10
    local margem = 14
    local y = self:titleBarHeight() + margem
    local largura = self:getWidth() - margem * 2
    local botaoLargura = math.floor((largura - 8) / 2)
    self.botaoLigar = self:smbCriarBotao(margem, y, botaoLargura, botaoAltura, "Ativar", self.smbLigar)
    self.botaoComparar = self:smbCriarBotao(margem + botaoLargura + 8, y, botaoLargura, botaoAltura, "VerOriginal", self.smbComparar)
    y = y + botaoAltura + 14
    self.controles = {}
    self.valores = {}
    self.rodas = {}
    self.leiturasRoda = {}
    self.botoesRoda = {}

    local abas = ISTabPanel:new(margem, y, largura, 0)
    abas:initialise()
    self:addChild(abas)
    self.abas = abas
    local linhaAltura = textoAltura + 12
    local linhas = 0
    local labelLargura = 0
    for _, grupo in pairs(GRUPOS) do
        local quantidade = 0
        for _, id in ipairs(grupo.ajustes) do
            if Faixas[id] then
                quantidade = quantidade + 1
                if grupo.secoes and grupo.secoes[id] then
                    quantidade = quantidade + 1
                end
                labelLargura = math.max(labelLargura, textos:MeasureStringX(fonte, getText(PREFIXO .. CONTROLES[id].texto)))
            end
        end
        linhas = math.max(linhas, quantidade)
    end
    local valorLargura = textos:MeasureStringX(fonte, "+3.00 EV")
    local paginaAltura = math.max(linhas * linhaAltura + 12, 80 + 7 * textoAltura)
    local rodaLado = math.min(104, math.floor(largura / #ZONAS) - 16)
    local temRodas = type(smbShadowFotoRoda) == "function" and Faixas.lift_h and Faixas.gamma_h and Faixas.gain_h
    if temRodas then
        paginaAltura = math.max(paginaAltura, rodaLado + textoAltura * 5 + 44)
    end
    abas:setHeight(abas.tabHeight + paginaAltura)

    self:smbCriarPerfis(abas, largura, paginaAltura, fonte, textoAltura, valorLargura)
    self:smbCriarTabela(abas, largura, paginaAltura, fonte, textoAltura, valorLargura)
    self:smbCriarGrupo(GRUPOS.luz, largura, paginaAltura, fonte, textoAltura, labelLargura, valorLargura)
    self:smbCriarGrupo(GRUPOS.cor, largura, paginaAltura, fonte, textoAltura, labelLargura, valorLargura)
    if temRodas then
        self:smbCriarRodas(abas, largura, paginaAltura, fonte, textoAltura, rodaLado)
    end
    self:smbCriarCurvas(abas, largura, paginaAltura, textoAltura)
    self:smbCriarHsl(abas, largura, paginaAltura, fonte, textoAltura, valorLargura)
    self:smbCriarEstilo(abas, largura, paginaAltura, fonte, textoAltura, valorLargura)
    if Faixas.vignette and Faixas.grain then
        self:smbCriarGrupo(GRUPOS.efeitos, largura, paginaAltura, fonte, textoAltura, labelLargura, valorLargura)
    end
    abas:activateView(getText(PREFIXO .. "Luz"))
    y = y + abas:getHeight() + margem
    self.botaoPadrao = self:smbCriarBotao(margem, y, botaoLargura, botaoAltura, "Restaurar", self.smbPadrao)
    self:setHeight(y + botaoAltura + margem)
end

function SMBShadowFotoPainel.smbAbrir()
    if not Disponivel then
        return nil
    end
    if not Instancia then
        local textos = getTextManager()
        local larguraBotao = textos:MeasureStringX(UIFont.Small, getText(PREFIXO .. "Desativar"))
        local larguraLeitura = textos:MeasureStringX(UIFont.Small, smbTextoLeituraRoda(360, 1))
        local largura = math.max(468, 2 * (larguraBotao + 24) + 36, #ZONAS * (larguraLeitura + 16) + 28)
        local x = math.max(0, getCore():getScreenWidth() - largura - 28)
        Instancia = Janela:new(x, 0, largura, 340)
        Instancia:setResizable(false)
        Instancia:setTitle(getText("UI_SMB_SHADOW_Foto"))
        Instancia:initialise()
        Instancia:addToUIManager()
        Instancia:setY(math.max(0, math.min(160, getCore():getScreenHeight() - Instancia:getHeight())))
    end
    Instancia:smbAtualizarControles()
    Instancia:setVisible(true)
    Instancia:bringToTop()
    return Instancia
end

local function smbAbrirPelasOpcoes()
    if not Disponivel then
        return
    end
    local tela = MainScreen and MainScreen.instance
    if tela and tela.inGame and tela:isVisible() then
        if tela.mainOptions:apply(true) == false then
            return
        end
        local tecla = getCore():getKey(KeybindId.MAIN_MENU)
        ToggleEscapeMenu(tecla > 0 and tecla or Keyboard.KEY_ESCAPE)
        if tela:isVisible() then
            return
        end
    end
    SMBShadowFotoPainel.smbAbrir()
end

function SMBShadowFotoPainel.smbMontarOpcoes(opcoes)
    Opcoes = opcoes
    if not opcoes:getOption("foto_painel") then
        opcoes:addTitle("UI_SMB_SHADOW_Foto")
        opcoes:addButton("foto_abrir", PREFIXO .. "AbrirPainel", PREFIXO .. "AbrirPainel_Dica", smbAbrirPelasOpcoes)
            :setEnabled(Disponivel)
        opcoes:addKeyBind("foto_painel", PREFIXO .. "AtalhoPainel", 0, PREFIXO .. "AtalhoPainel_Dica")
        opcoes:addKeyBind("foto_comparar", PREFIXO .. "Comparar", 0, PREFIXO .. "Comparar_Dica")
    end
end

local function smbRegistrarFaixa(id)
    local faixa = smbShadowFotoFaixa(id)
    local minimo, maximo, neutro, passo = string.match(faixa, "^([^;]+);([^;]+);([^;]+);([^;]+)$")
    if minimo then
        Faixas[id] = { minimo = tonumber(minimo), maximo = tonumber(maximo), neutro = tonumber(neutro), passo = tonumber(passo) }
        Ativo[id] = Faixas[id].neutro
    end
end

function SMBShadowFotoPainel.smbAplicarOpcoes()
    if not smbDisponivel() then
        return
    end
    if not Disponivel then
        smbShadowFotoPadrao()
        for id, controle in pairs(CONTROLES) do
            if not controle.interface then
                smbRegistrarFaixa(id)
            end
        end
        for _, zona in ipairs(ZONAS) do
            for _, eixo in ipairs({ "_h", "_s", "_l" }) do
                smbRegistrarFaixa(zona.id .. eixo)
            end
        end
        local ok, migrado = pcall(smbLerArquivo)
        if not ok then
            print("[SMB SHADOW FOTO] falha ao ler " .. ARQUIVO_ATIVO)
        elseif migrado then
            AlterouArquivo = true
            smbSalvar()
        end
        Disponivel = true
        Opcoes:getOption("foto_abrir"):setEnabled(true)
    end
    TeclaComparar = Opcoes:getOption("foto_comparar"):getValue()
    smbShadowFotoLigar(Ligada)
    if not Ligada then
        Comparando = false
        Dividindo = false
    end
    smbAplicarComparacao()
    if Instancia then
        Instancia:smbAtualizarControles()
    end
end

function SMBShadowFotoPainel.smbAoRenderizar()
    if not Disponivel or type(smbShadowFotoDesenhar) ~= "function" then
        return
    end
    local pressionada = TeclaComparar > 0 and isKeyDown(TeclaComparar)
    if pressionada ~= Segurando then
        Segurando = pressionada
        smbAplicarComparacao()
    end
    smbShadowFotoDesenhar()
end

function SMBShadowFotoPainel.smbTeclaPressionada(tecla)
    if not Disponivel or tecla <= 0 or tecla ~= Opcoes:getOption("foto_painel"):getValue() then
        return
    end
    if MainScreen and MainScreen.instance and MainScreen.instance:isVisible() then
        return
    end
    if Instancia and Instancia:isVisible() then
        Instancia:close()
    else
        SMBShadowFotoPainel.smbAbrir()
    end
end

function SMBShadowFotoPainel.smbSair()
    if Instancia then
        Instancia:close()
        Instancia:removeFromUIManager()
        Instancia = nil
    end
    if Disponivel then
        smbShadowFotoComparar(0)
        smbShadowFotoLigar(false)
    end
    Disponivel = false
    Ligada = false
    Faixas = {}
    Ativo = {}
    AlterouArquivo = false
    Comparando = false
    Dividindo = false
    PosicaoDivisao = 0.5
    Segurando = false
    TeclaComparar = 0
    Opcoes:getOption("foto_abrir"):setEnabled(false)
end
