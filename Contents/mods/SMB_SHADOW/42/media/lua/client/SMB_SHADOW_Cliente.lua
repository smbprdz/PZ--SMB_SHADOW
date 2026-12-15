--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |
require "PZAPI/ModOptions"
require "SMB_SHADOW_FotoPainel"

local SMB_SHADOW_ID = "SMB_SHADOW" -- espaco das opcoes do jogador
local SMB_SHADOW_FORCA_ALTA = 0.45 -- forca da sombra com sol alto no desenho de referencia
local SMB_SHADOW_FORCA_BAIXA = 0.32 -- forca da sombra com sol baixo no desenho de referencia
local SMB_SHADOW_RESOLUCOES = { "2048", "3072" } -- lado do mapa de sombra por nivel de qualidade
local SMB_SHADOW_CAPIM = { "nunca", "perto", "sempre" } -- modo do capim na ordem da lista
local SMB_SHADOW_LIMITES = { 0, 80, 40 } -- corpos com sombra na ordem da lista, zero sem limite
local SMB_SHADOW_LUZES = { 0, 2, 4, 8 } -- luzes do mundo com sombra ao mesmo tempo na ordem da lista
local SMB_SHADOW_OPCOES = nil -- instancia das opcoes nativas
local SMB_SHADOW_NO_MUNDO = false -- jogador dentro de um mundo
local SMB_SHADOW_TENTATIVAS = 0 -- espera limitada pela ponte Java do ZombieBuddy
local SMB_SHADOW_AVISADO = false -- uma linha de diagnostico por entrada no mundo
local SMB_SHADOW_RECUSOU = false -- uma linha por entrada no mundo quando o modulo recusa uma chave
local SMB_SHADOW_PARADA_ESPERA = 120 -- ticks entre duas consultas se as sombras pararam
local SMB_SHADOW_PARADA_CONTA = 0 -- ticks ate a proxima consulta
local SMB_SHADOW_PARADA_LARGURA = 450 -- largura do aviso, a do aviso vanilla do save (MainScreen.displayCheckSavefileModal); o texto quebra em linhas
local SMB_SHADOW_PARADA_ALTURA = 120 -- altura inicial do aviso, a do mesmo aviso vanilla; a janela cresce pelo texto e fica no meio da tela
local SMB_SHADOW_PARADA_MARGEM = 40 -- folga do aviso ate as bordas da tela
SMBShadowAviso = SMBShadowAviso or {} -- avisos do SHADOW, chamaveis pela sonda de prova

local function smbShadowValor(id, padrao)
    if SMB_SHADOW_OPCOES == nil then
        return padrao
    end
    local opcao = SMB_SHADOW_OPCOES:getOption(id)
    if opcao == nil then
        return padrao
    end
    local valor = opcao:getValue()
    if valor == nil then
        return padrao
    end
    return valor
end

local function smbShadowLigado()
    return smbShadowValor("sombras", true) == true
end

local function smbShadowEnviar(recusadas, chave, valor)
    local ok, aceito = pcall(smbShadowConfigure, chave, tostring(valor))
    if not ok or aceito ~= true then
        table.insert(recusadas, chave)
    end
end

local function smbShadowConfigurar()
    local recusadas = {}
    local fator = smbShadowValor("intensidade", 100) / 100
    smbShadowEnviar(recusadas, "intensidade", SMB_SHADOW_FORCA_ALTA * fator)
    smbShadowEnviar(recusadas, "intensidadebaixa", SMB_SHADOW_FORCA_BAIXA * fator)
    smbShadowEnviar(recusadas, "resolucao", SMB_SHADOW_RESOLUCOES[smbShadowValor("qualidade", 1)] or SMB_SHADOW_RESOLUCOES[1])
    smbShadowEnviar(recusadas, "lua", smbShadowValor("lua", true) == true)
    smbShadowEnviar(recusadas, "luzessombra", SMB_SHADOW_LUZES[smbShadowValor("luzes", 3)] or SMB_SHADOW_LUZES[3])
    smbShadowEnviar(recusadas, "arvores", smbShadowValor("arvores", true) == true)
    smbShadowEnviar(recusadas, "moitas", smbShadowValor("moitas", true) == true)
    smbShadowEnviar(recusadas, "capim", SMB_SHADOW_CAPIM[smbShadowValor("capim", 2)] or SMB_SHADOW_CAPIM[2])
    smbShadowEnviar(recusadas, "canteiros", smbShadowValor("canteiros", true) == true)
    smbShadowEnviar(recusadas, "corpos", smbShadowValor("corpos", true) == true)
    smbShadowEnviar(recusadas, "zumbis", smbShadowValor("roupas", false) == true and "completo" or "corpo")
    smbShadowEnviar(recusadas, "corposmax", SMB_SHADOW_LIMITES[smbShadowValor("limite", 1)] or SMB_SHADOW_LIMITES[1])
    smbShadowEnviar(recusadas, "veiculos", smbShadowValor("veiculos", true) == true)
    smbShadowEnviar(recusadas, "helicoptero", smbShadowValor("helicoptero", true) == true)
    smbShadowEnviar(recusadas, "receber", smbShadowValor("paredes", true) == true and "projetada" or "chao")
    smbShadowEnviar(recusadas, "soljanela", smbShadowValor("soljanela", true) == true)
    return recusadas
end

local function smbShadowAplicar()
    if not SMB_SHADOW_NO_MUNDO then
        return true
    end
    if type(smbShadowLigar) ~= "function" or type(smbShadowConfigure) ~= "function" then
        return false
    end
    SMBShadowFotoPainel.smbAplicarOpcoes()
    if type(smbShadowCameraRegular) == "function" then
        smbShadowCameraRegular(smbShadowValor("camera_respiracao", false) == true,
            smbShadowValor("camera_intensidade", 50) / 100)
    end
    if type(smbShadowCameraSeguimento) == "function" then
        smbShadowCameraSeguimento(smbShadowValor("camera_seguimento", false) == true,
            smbShadowValor("camera_suavidade", 60) / 100)
    end
    local recusadas = smbShadowConfigurar()
    if #recusadas > 0 and not SMB_SHADOW_RECUSOU then
        SMB_SHADOW_RECUSOU = true
        print("[SMB SHADOW] chaves recusadas pelo modulo: " .. table.concat(recusadas, ","))
    end
    local ok, aceito = pcall(smbShadowLigar, smbShadowLigado(), "SMB_SHADOW.opcoes")
    return ok and aceito == true
end

local function smbShadowEsperar()
    if SMB_SHADOW_TENTATIVAS <= 0 then
        Events.OnTick.Remove(smbShadowEsperar)
        return
    end
    SMB_SHADOW_TENTATIVAS = SMB_SHADOW_TENTATIVAS - 1
    if smbShadowAplicar() then
        SMB_SHADOW_TENTATIVAS = 0
        Events.OnTick.Remove(smbShadowEsperar)
    elseif SMB_SHADOW_TENTATIVAS == 0 and not SMB_SHADOW_AVISADO then
        SMB_SHADOW_AVISADO = true
        Events.OnTick.Remove(smbShadowEsperar)
        local mostrado, erro = pcall(SMBShadowAviso.smbSemModulo)
        if not mostrado then
            print("[SMB SHADOW] aviso de modulo ausente falhou: " .. tostring(erro))
        end
    end
end

local function smbShadowParadaTexto(registro)
    local corte = string.find(registro, "|", 1, true)
    local tipo = corte and string.sub(registro, 1, corte - 1) or "interno"
    local motivo = corte and string.sub(registro, corte + 1) or registro
    motivo = string.gsub(motivo, "[<>]", "")
    local mostrado = string.gsub(string.gsub(motivo, ":", ": "), "(%S%S%S%S%S%S%S%S%S%S%S%S%S%S%S%S%S%S%S%S)", "%1 ")
    local causa = "UI_SMB_SHADOW_Parou_Interno"
    local passos = "UI_SMB_SHADOW_Parou_Passos"
    if string.find(motivo, "requer_opengl_33", 1, true) ~= nil then
        causa = "UI_SMB_SHADOW_Parou_OpenGL"
        passos = "UI_SMB_SHADOW_Parou_OpenGL_Passos"
    elseif tipo == "placa" then
        causa = "UI_SMB_SHADOW_Parou_Placa"
        passos = "UI_SMB_SHADOW_Parou_Placa_Passos"
    end
    if tipo == "recusa" then
        causa = "UI_SMB_SHADOW_Parou_Recusa"
        passos = "UI_SMB_SHADOW_Parou_Recusa_Passos"
    end
    if string.find(motivo, "^encaixe") ~= nil then
        causa = "UI_SMB_SHADOW_Parou_Encaixe"
        passos = "UI_SMB_SHADOW_Parou_Encaixe_Passos"
    end
    return getText("UI_SMB_SHADOW_Nome") .. " <LINE> <LINE> " .. getText(causa)
        .. " <LINE> <LINE> " .. getText(passos)
        .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Parou_Codigo", mostrado), tipo, motivo
end

local function smbShadowJanela(texto)
    if ISModalRichText == nil then
        return
    end
    local largura = math.min(SMB_SHADOW_PARADA_LARGURA, getCore():getScreenWidth() - SMB_SHADOW_PARADA_MARGEM)
    local aviso = ISModalRichText:new(getCore():getScreenWidth() / 2 - largura / 2, getCore():getScreenHeight() / 2 - SMB_SHADOW_PARADA_ALTURA / 2,
        largura, SMB_SHADOW_PARADA_ALTURA, texto, false)
    aviso:initialise()
    aviso:addToUIManager()
    aviso:setAlwaysOnTop(true)
    if JoypadState.players[1] then
        JoypadState.players[1].focus = aviso
    end
end

local function smbShadowAvisarParada(registro)
    local texto, tipo, motivo = smbShadowParadaTexto(registro)
    print("[SMB SHADOW] aviso na tela: as sombras pararam nesta sessao (" .. tipo .. ") " .. motivo)
    smbShadowJanela(texto)
end

local function smbShadowAvisarSemModulo()
    print("[SMB SHADOW] aviso na tela: modulo Java indisponivel; confira o ZombieBuddy e a aprovacao do jar do SMB SHADOW")
    smbShadowJanela(getText("UI_SMB_SHADOW_Nome") .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Sem_Modulo")
        .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Sem_Modulo_Passos"))
end

SMBShadowAviso.smbParada = smbShadowAvisarParada
SMBShadowAviso.smbSemModulo = smbShadowAvisarSemModulo

local function smbShadowVigiarParada()
    SMB_SHADOW_PARADA_CONTA = SMB_SHADOW_PARADA_CONTA - 1
    if SMB_SHADOW_PARADA_CONTA > 0 then
        return
    end
    SMB_SHADOW_PARADA_CONTA = SMB_SHADOW_PARADA_ESPERA
    if type(smbShadowConferirEncaixe) == "function" then
        pcall(smbShadowConferirEncaixe)
    end
    if type(smbShadowParadaNova) ~= "function" then
        return
    end
    local ok, registro = pcall(smbShadowParadaNova)
    if ok and type(registro) == "string" and registro ~= "" then
        local mostrado, erro = pcall(smbShadowAvisarParada, registro)
        if not mostrado then
            print("[SMB SHADOW] aviso de parada falhou: " .. tostring(erro) .. " registro=" .. registro)
        end
    end
end

local function smbShadowEntrar()
    pcall(PZAPI.ModOptions.load, PZAPI.ModOptions)
    SMB_SHADOW_NO_MUNDO = true
    SMB_SHADOW_AVISADO = false
    SMB_SHADOW_RECUSOU = false
    SMB_SHADOW_TENTATIVAS = 120
    Events.OnTick.Remove(smbShadowEsperar)
    Events.OnTick.Add(smbShadowEsperar)
    SMB_SHADOW_PARADA_CONTA = SMB_SHADOW_PARADA_ESPERA
    Events.OnTick.Remove(smbShadowVigiarParada)
    Events.OnTick.Add(smbShadowVigiarParada)
end

local function smbShadowSair()
    SMB_SHADOW_NO_MUNDO = false
    SMBShadowFotoPainel.smbSair()
    if type(smbShadowCameraRegular) == "function" then
        smbShadowCameraRegular(false, 0)
    end
    if type(smbShadowCameraSeguimento) == "function" then
        smbShadowCameraSeguimento(false, 0)
    end
    SMB_SHADOW_TENTATIVAS = 0
    Events.OnTick.Remove(smbShadowEsperar)
    Events.OnTick.Remove(smbShadowVigiarParada)
    if type(smbShadowLigar) == "function" then
        pcall(smbShadowLigar, false, "SMB_SHADOW.sair")
    end
end

local function smbShadowMontarOpcoes()
    local opcoes = PZAPI.ModOptions:getOptions(SMB_SHADOW_ID)
    if not opcoes then
        opcoes = PZAPI.ModOptions:create(SMB_SHADOW_ID, "UI_SMB_SHADOW_Nome")
    end
    if not opcoes:getOption("sombras") then
        opcoes:addTickBox("sombras", "UI_SMB_SHADOW_Sombras", true, "UI_SMB_SHADOW_Sombras_Dica")

        opcoes:addTitle("UI_SMB_SHADOW_Titulo_Qualidade")
        local qualidade = opcoes:addComboBox("qualidade", "UI_SMB_SHADOW_Qualidade", "UI_SMB_SHADOW_Qualidade_Dica")
        qualidade:addItem("UI_SMB_SHADOW_Qualidade_Equilibrada", true)
        qualidade:addItem("UI_SMB_SHADOW_Qualidade_Alta", false)
        opcoes:addSlider("intensidade", "UI_SMB_SHADOW_Intensidade", 50, 150, 5, 100, "UI_SMB_SHADOW_Intensidade_Dica")

        opcoes:addTitle("UI_SMB_SHADOW_Titulo_Noite")
        opcoes:addTickBox("lua", "UI_SMB_SHADOW_Lua", true, "UI_SMB_SHADOW_Lua_Dica")
        local luzes = opcoes:addComboBox("luzes", "UI_SMB_SHADOW_Luzes", "UI_SMB_SHADOW_Luzes_Dica")
        luzes:addItem("UI_SMB_SHADOW_Luzes_Nenhuma", false)
        luzes:addItem("UI_SMB_SHADOW_Luzes_2", false)
        luzes:addItem("UI_SMB_SHADOW_Luzes_4", true)
        luzes:addItem("UI_SMB_SHADOW_Luzes_8", false)

        opcoes:addTitle("UI_SMB_SHADOW_Titulo_Projetam")
        opcoes:addTickBox("arvores", "UI_SMB_SHADOW_Arvores", true, "UI_SMB_SHADOW_Arvores_Dica")
        opcoes:addTickBox("moitas", "UI_SMB_SHADOW_Moitas", true, "UI_SMB_SHADOW_Moitas_Dica")
        local capim = opcoes:addComboBox("capim", "UI_SMB_SHADOW_Capim", "UI_SMB_SHADOW_Capim_Dica")
        capim:addItem("UI_SMB_SHADOW_Capim_Nunca", false)
        capim:addItem("UI_SMB_SHADOW_Capim_Perto", true)
        capim:addItem("UI_SMB_SHADOW_Capim_Sempre", false)
        opcoes:addTickBox("canteiros", "UI_SMB_SHADOW_Canteiros", true, "UI_SMB_SHADOW_Canteiros_Dica")
        opcoes:addTickBox("corpos", "UI_SMB_SHADOW_Corpos", true, "UI_SMB_SHADOW_Corpos_Dica")
        opcoes:addTickBox("roupas", "UI_SMB_SHADOW_Roupas", false, "UI_SMB_SHADOW_Roupas_Dica")
        local limite = opcoes:addComboBox("limite", "UI_SMB_SHADOW_Limite", "UI_SMB_SHADOW_Limite_Dica")
        limite:addItem("UI_SMB_SHADOW_Limite_Todos", true)
        limite:addItem("UI_SMB_SHADOW_Limite_80", false)
        limite:addItem("UI_SMB_SHADOW_Limite_40", false)
        opcoes:addTickBox("veiculos", "UI_SMB_SHADOW_Veiculos", true, "UI_SMB_SHADOW_Veiculos_Dica")
        opcoes:addTickBox("helicoptero", "UI_SMB_SHADOW_Helicoptero", true, "UI_SMB_SHADOW_Helicoptero_Dica")

        opcoes:addTitle("UI_SMB_SHADOW_Titulo_Casa")
        opcoes:addTickBox("soljanela", "UI_SMB_SHADOW_Soljanela", true, "UI_SMB_SHADOW_Soljanela_Dica")

        opcoes:addTitle("UI_SMB_SHADOW_Titulo_Avancado")
        opcoes:addTickBox("paredes", "UI_SMB_SHADOW_Paredes", true, "UI_SMB_SHADOW_Paredes_Dica")
    end
    if not opcoes:getOption("camera_respiracao") then
        opcoes:addTitle("UI_SMB_SHADOW_Camera")
        opcoes:addTickBox("camera_seguimento", "UI_SMB_SHADOW_CameraSeguimento", false, "UI_SMB_SHADOW_CameraSeguimento_Dica")
        opcoes:addSlider("camera_suavidade", "UI_SMB_SHADOW_CameraSuavidade",
            0, 100, 5, 60, "UI_SMB_SHADOW_CameraSuavidade_Dica")
        opcoes:addTickBox("camera_respiracao", "UI_SMB_SHADOW_CameraRespira", false, "UI_SMB_SHADOW_CameraRespira_Dica")
        opcoes:addSlider("camera_intensidade", "UI_SMB_SHADOW_CameraIntensidade",
            0, 100, 5, 50, "UI_SMB_SHADOW_CameraIntensidade_Dica")
    end
    SMBShadowFotoPainel.smbMontarOpcoes(opcoes)
    opcoes.apply = smbShadowAplicar
    SMB_SHADOW_OPCOES = opcoes
end

smbShadowMontarOpcoes()
Events.OnGameStart.Add(smbShadowEntrar)
Events.OnPostRender.Add(SMBShadowFotoPainel.smbAoRenderizar)
Events.OnKeyPressed.Add(SMBShadowFotoPainel.smbTeclaPressionada)
Events.OnMainMenuEnter.Add(smbShadowSair)
Events.OnDisconnect.Add(smbShadowSair)
