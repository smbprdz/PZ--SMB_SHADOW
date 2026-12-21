--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

local PASTA = "SMB_SHADOW_Foto/" -- arquivo ativo e coleção de looks
local INDICE = PASTA .. "perfis.txt" -- índice também funciona em versão sem listagem do disco
local EXEMPLOS = { -- chaves fixas e ajustes de partida
    {id = "neutro", texto = "PerfilNeutro", dados = ""},
    {id = "frio", texto = "PerfilFrio", dados = "contrast=0.15\ntemperature=-0.18\nsaturation=-0.18\nvibrance=0.1\nlift_h=200\nlift_s=0.2\nvignette=0.25\ngrain=0.12\n"},
    {id = "dourado", texto = "PerfilDourado", dados = "exposure=0.1\ncontrast=0.1\ntemperature=0.3\nvibrance=0.15\nvignette=0.18\n"},
    {id = "noite", texto = "PerfilNoite", dados = "exposure=0.2\nshadows=0.3\nblacks=-0.1\ntemperature=-0.12\nvignette=0.3\ngrain=0.08\n"}
}
local SMB_SHADOW_RESERVADOS = {CON = true, PRN = true, AUX = true, NUL = true, COM1 = true, COM2 = true, COM3 = true, COM4 = true, COM5 = true, COM6 = true, COM7 = true, COM8 = true, COM9 = true, LPT1 = true, LPT2 = true, LPT3 = true, LPT4 = true, LPT5 = true, LPT6 = true, LPT7 = true, LPT8 = true, LPT9 = true} -- nomes que o ModStorage da 42.23 recusa com erro (FileName.RESERVED_NAMES, a parte antes do primeiro ponto em maiusculas)

SMBShadowFotoPerfis = { exemplos = EXEMPLOS }

local function smbArmazenamento()
    return type(getModStorage) == "function" and getModStorage("SMB_SHADOW") or nil
end

function SMBShadowFotoPerfis.smbLer(caminho)
    local storage = smbArmazenamento()
    local leitor
    if storage then
        leitor = storage:reader(caminho)
    else
        leitor = getFileReader(caminho, false)
    end
    if not leitor then
        return nil
    end
    local linhas = {}
    local total = 0
    local linha = leitor:readLine()
    while linha and total <= 16384 do
        total = total + #linha + 1
        linhas[#linhas + 1] = linha
        linha = leitor:readLine()
    end
    leitor:close()
    return total <= 16384 and table.concat(linhas, "\n") or nil
end

function SMBShadowFotoPerfis.smbGravar(caminho, dados)
    local storage = smbArmazenamento()
    local escritor
    if storage then
        escritor = storage:writer(caminho)
    else
        escritor = getFileWriter(caminho, true, false)
    end
    if not escritor then
        return false
    end
    escritor:write(dados)
    escritor:close()
    return true
end

function SMBShadowFotoPerfis.smbPastaCompartilhada()
    if smbArmazenamento() then
        return "Zomboid/mod_storage/smb_shadow/" .. PASTA .. "perfis/"
    end
    return "Zomboid/Lua/" .. PASTA .. "perfis/"
end

local function smbNomeValido(nome)
    return type(nome) == "string" and #nome <= 32 and string.match(nome, "^[A-Za-z0-9][A-Za-z0-9 _-]*$")
        and not string.match(nome, " $") and not SMB_SHADOW_RESERVADOS[string.upper(string.match(nome, "^[^.]*"))]
end

local function smbCaminho(nome)
    return PASTA .. "perfis/" .. nome .. ".txt"
end

local function smbEncontra(nomes, nome)
    if nome then
        local chave = string.lower(nome)
        for i, existente in ipairs(nomes) do
            if string.lower(existente) == chave then
                return i
            end
        end
    end
end

function SMBShadowFotoPerfis.smbNomes()
    local nomes = {}
    local indice = SMBShadowFotoPerfis.smbLer(INDICE) or ""
    for nome in string.gmatch(indice, "[^\n]+") do
        if smbNomeValido(nome) and not smbEncontra(nomes, nome) then
            nomes[#nomes + 1] = nome
        end
    end
    table.sort(nomes)
    return nomes
end

function SMBShadowFotoPerfis.smbDados(perfil)
    if perfil then
        if perfil.dados then
            return "versao=2\n" .. perfil.dados
        end
        if smbNomeValido(perfil.nome) then
            return SMBShadowFotoPerfis.smbLer(smbCaminho(perfil.nome))
        end
    end
end

local function smbTextoImportado(dados)
    if type(dados) ~= "string" or #dados > 16384 then
        return nil
    end
    dados = string.gsub(dados, "\r\n", "\n")
    if not string.match(dados .. "\n", "^versao=[12]\n") then
        return nil
    end
    for linha in string.gmatch(dados, "[^\n]+") do
        if not string.match(linha, "^[a-z_]+=[^\r]*$") then
            return nil
        end
    end
    return dados
end

function SMBShadowFotoPerfis.smbExportar(perfil)
    local dados = smbTextoImportado(SMBShadowFotoPerfis.smbDados(perfil))
    if not dados then
        return "PerfilSelecao"
    end
    Clipboard.setClipboard(dados .. "\n")
    return ""
end

function SMBShadowFotoPerfis.smbMudar(acao, perfil, nome, estado)
    local nomes = SMBShadowFotoPerfis.smbNomes()
    local selecionado = perfil and smbEncontra(nomes, perfil.nome)
    if acao == "apagar" then
        if not selecionado then
            return "PerfilSelecao"
        end
        local antigo = table.remove(nomes, selecionado)
        if not SMBShadowFotoPerfis.smbGravar(INDICE, table.concat(nomes, "\n")) then
            return "PerfilFalha"
        end
        local storage = smbArmazenamento()
        if storage then
            storage:delete(smbCaminho(antigo))
        else
            SMBShadowFotoPerfis.smbGravar(smbCaminho(antigo), "")
        end
        return ""
    end
    if not smbNomeValido(nome) then
        return "PerfilNomeInvalido"
    end
    local existente = smbEncontra(nomes, nome)
    if existente then
        return "PerfilExiste"
    end
    if acao == "renomear" and not selecionado then
        return "PerfilSelecao"
    end
    local dados
    if acao == "importar" or acao == "importar_texto" then
        local texto = acao == "importar" and SMBShadowFotoPerfis.smbLer(smbCaminho(nome)) or estado
        dados = smbTextoImportado(texto)
        if not dados then
            return "PerfilFalha"
        end
    elseif acao == "salvar" then
        dados = estado
    else
        dados = SMBShadowFotoPerfis.smbDados(perfil)
    end
    if not dados or dados == "" then
        return "PerfilSelecao"
    end
    if #nomes >= 100 and acao ~= "renomear" then
        return "PerfilLimite"
    end
    if acao ~= "importar" and not SMBShadowFotoPerfis.smbGravar(smbCaminho(nome), dados) then
        return "PerfilFalha"
    end
    local anterior = nil
    if acao == "renomear" then
        anterior = nomes[selecionado]
        nomes[selecionado] = nome
    else
        nomes[#nomes + 1] = nome
    end
    if not SMBShadowFotoPerfis.smbGravar(INDICE, table.concat(nomes, "\n")) then
        return "PerfilFalha"
    end
    if anterior then
        local storage = smbArmazenamento()
        if storage then
            storage:delete(smbCaminho(anterior))
        else
            SMBShadowFotoPerfis.smbGravar(smbCaminho(anterior), "")
        end
    end
    return ""
end
