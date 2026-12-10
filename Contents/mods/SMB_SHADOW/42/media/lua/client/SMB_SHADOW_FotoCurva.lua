--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "ISUI/ISPanel"

local CORES = { m = {0.95, 0.95, 0.95}, r = {1, 0.40, 0.40}, g = {0.48, 0.91, 0.49},
    b = {0.50, 0.68, 1} } -- destaque por canal

SMBShadowFotoCurvaEditor = ISPanel:derive("SMBShadowFotoCurvaEditor")

function SMBShadowFotoCurvaEditor:new(x, y, largura, altura, salvar)
    local o = ISPanel.new(self, x, y, largura, altura)
    o.salvar = salvar
    o.canal = "m"
    o.pontos = {}
    o.amostras = {}
    o.margem = 9
    return o
end

function SMBShadowFotoCurvaEditor:smbLer(canal)
    self.canal = canal
    self.pontos = {}
    self.amostras = {}
    for entrada, saida in string.gmatch(smbShadowFotoCurvaLer(canal), "([^,;]+),([^;]+)") do
        table.insert(self.pontos, {x = tonumber(entrada), y = tonumber(saida)})
    end
    for valor in string.gmatch(smbShadowFotoCurvaAmostras(canal), "[^;]+") do
        self.amostras[#self.amostras + 1] = tonumber(valor)
    end
end

function SMBShadowFotoCurvaEditor:smbEnviar()
    local pares = {}
    for _, ponto in ipairs(self.pontos) do
        pares[#pares + 1] = string.format("%.5f,%.5f", ponto.x, ponto.y)
    end
    if smbShadowFotoCurva(self.canal, table.concat(pares, ";")) then
        self.alterado = true
    end
    self:smbLer(self.canal)
end

function SMBShadowFotoCurvaEditor:smbMouse(x, y)
    return math.max(0, math.min(1, (x - self.margem) / (self.width - 2 * self.margem))),
        math.max(0, math.min(1, 1 - (y - self.margem) / (self.height - 2 * self.margem)))
end

function SMBShadowFotoCurvaEditor:smbEncontrar(x, y)
    local distancia = 64
    local indice = nil
    for i, ponto in ipairs(self.pontos) do
        local px = self.margem + ponto.x * (self.width - 2 * self.margem)
        local py = self.margem + (1 - ponto.y) * (self.height - 2 * self.margem)
        local quadrado = (px - x) ^ 2 + (py - y) ^ 2
        if quadrado <= distancia then
            distancia = quadrado
            indice = i
        end
    end
    return indice
end

function SMBShadowFotoCurvaEditor:smbMover(x, y)
    local i = self.selecionado
    local ponto = self.pontos[i]
    local entrada, saida = self:smbMouse(x, y)
    if i == 1 or i == #self.pontos then
        entrada = ponto.x
    else
        entrada = math.max(self.pontos[i - 1].x + 0.01, math.min(self.pontos[i + 1].x - 0.01, entrada))
    end
    if math.abs(entrada - ponto.x) > 0.0001 or math.abs(saida - ponto.y) > 0.0001 then
        ponto.x, ponto.y = entrada, saida
        self:smbEnviar()
    end
end

function SMBShadowFotoCurvaEditor:onMouseDown(x, y)
    self.selecionado = self:smbEncontrar(x, y)
    if not self.selecionado and #self.pontos < 8 then
        local entrada, saida = self:smbMouse(x, y)
        for i = 2, #self.pontos do
            if entrada > self.pontos[i - 1].x + 0.01 and entrada < self.pontos[i].x - 0.01 then
                self.selecionado = i
                table.insert(self.pontos, i, {x = entrada, y = saida})
                self:smbEnviar()
                break
            end
        end
    end
    if self.selecionado then
        self:setCapture(true)
        self:smbMover(x, y)
    end
    return true
end

function SMBShadowFotoCurvaEditor:onMouseMove(dx, dy)
    if self.selecionado then
        self:smbMover(self:getMouseX(), self:getMouseY())
        return true
    end
end

function SMBShadowFotoCurvaEditor:onMouseMoveOutside(dx, dy)
    return self:onMouseMove(dx, dy)
end

function SMBShadowFotoCurvaEditor:smbSoltar()
    if self.selecionado then
        self.selecionado = nil
        self:setCapture(false)
    end
    if self.alterado then
        self.alterado = false
        self.salvar()
    end
end

function SMBShadowFotoCurvaEditor:onMouseUp(x, y)
    self:smbSoltar()
    return true
end

function SMBShadowFotoCurvaEditor:onMouseUpOutside(x, y)
    self:smbSoltar()
end

function SMBShadowFotoCurvaEditor:onRightMouseUp(x, y)
    local ponto = self:smbEncontrar(x, y)
    if ponto and ponto > 1 and ponto < #self.pontos then
        table.remove(self.pontos, ponto)
        self:smbEnviar()
        self:smbSoltar()
    end
    return true
end

function SMBShadowFotoCurvaEditor:update()
    ISPanel.update(self)
    if self.selecionado then
        if not isMouseButtonDown(0) or not self:getIsVisible() then
            self:smbSoltar()
        else
            self:smbMover(self:getMouseX(), self:getMouseY())
        end
    end
end

function SMBShadowFotoCurvaEditor:render()
    local m = self.margem
    local w, h = self.width - 2 * m, self.height - 2 * m
    for i = 0, 4 do
        local t = i / 4
        self:drawRect(m + t * w, m, 1, h, 0.23, 1, 1, 1)
        self:drawRect(m, m + t * h, w, 1, 0.23, 1, 1, 1)
    end
    local ax, ay = self:getAbsoluteX() + m, self:getAbsoluteY() + m
    self:drawLine2(ax, ay + h, ax + w, ay, 0.28, 1, 1, 1)
    local cor = CORES[self.canal]
    local n = #self.amostras - 1
    for i = 1, n do
        self:drawLine2(ax + w * (i - 1) / n, ay + h * (1 - self.amostras[i]), ax + w * i / n,
            ay + h * (1 - self.amostras[i + 1]), 1, cor[1], cor[2], cor[3])
    end
    for _, ponto in ipairs(self.pontos) do
        local x, y = m + w * ponto.x, m + h * (1 - ponto.y)
        self:drawRect(x - 3, y - 3, 7, 7, 1, cor[1], cor[2], cor[3])
        self:drawRectBorder(x - 4, y - 4, 9, 9, 0.9, 0, 0, 0)
    end
end
