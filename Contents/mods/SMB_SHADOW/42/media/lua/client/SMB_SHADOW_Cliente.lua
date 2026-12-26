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
local SMB_SHADOW_PARADA_VISTA = false -- aviso de parada ja mostrado nesta entrada no mundo
local SMB_SHADOW_PARADA_LARGURA = 450 -- largura do aviso, a do aviso vanilla do save (MainScreen.displayCheckSavefileModal); o texto quebra em linhas
local SMB_SHADOW_PARADA_ALTURA = 120 -- altura inicial do aviso, a do mesmo aviso vanilla; a janela cresce pelo texto e fica no meio da tela
local SMB_SHADOW_PARADA_MARGEM = 40 -- folga do aviso ate as bordas da tela
local SMB_SHADOW_MONTADO = false -- programas de sombra ja pedidos nesta sessao
local SMB_SHADOW_LIGAR_DEPOIS = false -- sombras ligadas no meio do jogo, a espera dos programas
local SMB_SHADOW_CODIGO_QUEBRA = " <LINE> " -- quebra de linha do ISRichTextPanel vanilla entre os pedacos de um trecho do codigo maior que a linha; nao acrescenta letra ao codigo
local SMB_SHADOW_CODIGO_SO_SINAL = 3.5 -- nivel do corte que deixaria a linha so com sinais: depois dos cortes naturais (1 a 3), antes de partir um nome (4 e 5)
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

local function smbShadowMontar()
    if type(smbShadowMontarProgramas) == "function" then
        local ok, pedido = pcall(smbShadowMontarProgramas)
        SMB_SHADOW_MONTADO = SMB_SHADOW_MONTADO or (ok and pedido == true)
    end
    return SMB_SHADOW_MONTADO
end

local function smbShadowEsperarMontagem()
    if type(smbShadowEsperarProgramas) == "function" then
        pcall(smbShadowEsperarProgramas, type(isClient) == "function" and isClient() == true)
    end
end

local function smbShadowLigarDepois()
    if type(smbShadowProgramasPendentes) == "function" and smbShadowProgramasPendentes() == true then
        return
    end
    SMB_SHADOW_LIGAR_DEPOIS = false
    Events.OnTick.Remove(smbShadowLigarDepois)
    if SMB_SHADOW_NO_MUNDO then
        pcall(smbShadowLigar, smbShadowLigado(), "SMB_SHADOW.opcoes")
    end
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
    if smbShadowLigado() and not SMB_SHADOW_MONTADO and smbShadowMontar() then
        SMB_SHADOW_LIGAR_DEPOIS = true
        Events.OnTick.Remove(smbShadowLigarDepois)
        Events.OnTick.Add(smbShadowLigarDepois)
    end
    if SMB_SHADOW_LIGAR_DEPOIS and smbShadowLigado() then
        return true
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
        local carregou = type(smbShadowLigar) == "function" and type(smbShadowConfigure) == "function"
        local mostrado, erro = pcall(carregou and SMBShadowAviso.smbNaoPronto or SMBShadowAviso.smbSemModulo)
        if not mostrado then
            print("[SMB SHADOW] aviso de modulo ausente falhou: " .. tostring(erro))
        end
    end
end

local function smbShadowCodigoSinal(c)
    return c ~= nil and ((c >= 33 and c <= 47) or (c >= 58 and c <= 64) or (c >= 91 and c <= 96) or (c >= 123 and c <= 126))
end

local function smbShadowCodigoClasse(c)
    if c == nil then
        return nil
    elseif c >= 97 and c <= 122 then
        return "minuscula"
    elseif c >= 65 and c <= 90 then
        return "maiuscula"
    elseif c >= 48 and c <= 57 then
        return "digito"
    end
    return nil
end

local function smbShadowCodigoNivel(trecho, i)
    local a, b = string.byte(trecho, i), string.byte(trecho, i + 1)
    if a == 58 then
        return 1
    elseif smbShadowCodigoSinal(a) then
        return 2
    elseif smbShadowCodigoSinal(b) then
        return 3
    end
    local ca, cb, cc = smbShadowCodigoClasse(a), smbShadowCodigoClasse(b), smbShadowCodigoClasse(string.byte(trecho, i + 2))
    if (ca == "minuscula" and cb == "maiuscula") or (ca == "maiuscula" and cb == "maiuscula" and cc == "minuscula")
        or (ca ~= nil and cb ~= nil and (ca == "digito") ~= (cb == "digito")) then
        return 4
    elseif a >= 55296 and a <= 56319 then
        return nil
    end
    return 5
end

local function smbShadowCodigoCorte(trecho, fonte, largura)
    local cabe = 0
    for i = 1, string.len(trecho) - 1 do
        if getTextManager():MeasureStringX(fonte, string.sub(trecho, 1, i)) > largura then
            break
        end
        cabe = i
    end
    local corte, melhor, temLetra = 0, 6, false
    for i = 1, cabe do
        local nivel = smbShadowCodigoNivel(trecho, i)
        temLetra = temLetra or not smbShadowCodigoSinal(string.byte(trecho, i))
        if nivel ~= nil and not temLetra then
            nivel = math.max(nivel, SMB_SHADOW_CODIGO_SO_SINAL)
        end
        if nivel ~= nil and nivel <= melhor then
            corte, melhor = i, nivel
        end
    end
    if corte == 0 then
        corte = smbShadowCodigoNivel(trecho, 1) == nil and 2 or 1
    end
    return corte
end

local function smbShadowCodigoPalavra(palavra, fonte, largura)
    local pedacos = {}
    local resto = palavra
    while resto ~= "" and getTextManager():MeasureStringX(fonte, resto) > largura do
        local corte = smbShadowCodigoCorte(resto, fonte, largura)
        table.insert(pedacos, string.sub(resto, 1, corte))
        resto = string.sub(resto, corte + 1)
    end
    if resto ~= "" then
        table.insert(pedacos, resto)
    end
    return table.concat(pedacos, SMB_SHADOW_CODIGO_QUEBRA)
end

local function smbShadowCodigoQuebrado(codigo, painel)
    local fonte = painel.defaultFont
    local largura = painel.maxLineWidth or (painel.width - painel.marginRight - painel.marginLeft)
    local partes = {}
    local inicio = 1
    while true do
        local a, b = string.find(codigo, "[^ \n]+", inicio)
        if a == nil then
            table.insert(partes, string.sub(codigo, inicio))
            break
        end
        table.insert(partes, string.sub(codigo, inicio, a - 1))
        table.insert(partes, smbShadowCodigoPalavra(string.sub(codigo, a, b), fonte, largura))
        inicio = b + 1
    end
    return table.concat(partes)
end

local function smbShadowParadaTexto(registro)
    local corte = string.find(registro, "|", 1, true)
    local tipo = corte and string.sub(registro, 1, corte - 1) or "interno"
    local motivo = corte and string.sub(registro, corte + 1) or registro
    motivo = string.gsub(motivo, "[<>]", "")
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
        .. " <LINE> <LINE> " .. getText(passos), tipo, motivo
end

local function smbShadowJanela(texto, codigo)
    if ISModalRichText == nil then
        return
    end
    local largura = math.min(SMB_SHADOW_PARADA_LARGURA, getCore():getScreenWidth() - SMB_SHADOW_PARADA_MARGEM)
    local aviso = ISModalRichText:new(getCore():getScreenWidth() / 2 - largura / 2, getCore():getScreenHeight() / 2 - SMB_SHADOW_PARADA_ALTURA / 2,
        largura, SMB_SHADOW_PARADA_ALTURA, texto, false)
    aviso:initialise()
    if codigo ~= nil then
        aviso.text = texto .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Parou_Codigo", smbShadowCodigoQuebrado(codigo, aviso.chatText))
        aviso.chatText.text = aviso.text
        aviso.chatText:paginate()
    end
    aviso:addToUIManager()
    aviso:setAlwaysOnTop(true)
    if JoypadState.players[1] then
        JoypadState.players[1].focus = aviso
    end
end

local function smbShadowAvisarParada(registro)
    SMB_SHADOW_PARADA_VISTA = true
    local texto, tipo, motivo = smbShadowParadaTexto(registro)
    print("[SMB SHADOW] aviso na tela: as sombras pararam nesta sessao (" .. tipo .. ") " .. motivo)
    smbShadowJanela(texto, motivo)
end

local function smbShadowAvisarSemModulo()
    print("[SMB SHADOW] aviso na tela: modulo Java indisponivel; confira o ZombieBuddy e a aprovacao do jar do SMB SHADOW")
    smbShadowJanela(getText("UI_SMB_SHADOW_Nome") .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Sem_Modulo")
        .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Sem_Modulo_Passos"))
end

local function smbShadowAvisarNaoPronto()
    if SMB_SHADOW_PARADA_VISTA then
        return
    end
    if type(smbShadowParadaNova) == "function" then
        local ok, registro = pcall(smbShadowParadaNova)
        if ok and type(registro) == "string" and registro ~= "" then
            smbShadowAvisarParada(registro)
            return
        end
    end
    print("[SMB SHADOW] aviso na tela: modulo Java carregado, mas nao ficou pronto nesta sessao")
    smbShadowJanela(getText("UI_SMB_SHADOW_Nome") .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Nao_Pronto")
        .. " <LINE> <LINE> " .. getText("UI_SMB_SHADOW_Nao_Pronto_Passos"))
end

SMBShadowAviso.smbParada = smbShadowAvisarParada
SMBShadowAviso.smbSemModulo = smbShadowAvisarSemModulo
SMBShadowAviso.smbNaoPronto = smbShadowAvisarNaoPronto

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
    smbShadowEsperarMontagem()
    pcall(PZAPI.ModOptions.load, PZAPI.ModOptions)
    SMB_SHADOW_NO_MUNDO = true
    SMB_SHADOW_AVISADO = false
    SMB_SHADOW_PARADA_VISTA = false
    if type(smbShadowParadaRearmar) == "function" then
        pcall(smbShadowParadaRearmar)
    end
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
    SMB_SHADOW_LIGAR_DEPOIS = false
    Events.OnTick.Remove(smbShadowEsperar)
    Events.OnTick.Remove(smbShadowLigarDepois)
    Events.OnTick.Remove(smbShadowVigiarParada)
    if type(smbShadowLigar) == "function" then
        pcall(smbShadowLigar, false, "SMB_SHADOW.sair")
    end
end

local function smbShadowCarregarMundo()
    pcall(PZAPI.ModOptions.load, PZAPI.ModOptions)
    if smbShadowLigado() then
        smbShadowMontar()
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
Events.OnPreMapLoad.Add(smbShadowCarregarMundo)
Events.OnGameStart.Add(smbShadowEntrar)
Events.OnPostRender.Add(SMBShadowFotoPainel.smbAoRenderizar)
Events.OnKeyPressed.Add(SMBShadowFotoPainel.smbTeclaPressionada)
Events.OnMainMenuEnter.Add(smbShadowSair)
Events.OnDisconnect.Add(smbShadowSair)
