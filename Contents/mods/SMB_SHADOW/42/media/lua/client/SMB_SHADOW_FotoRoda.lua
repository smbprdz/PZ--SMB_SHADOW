--        __     __
-- _|_   (_ ||\/|__) /\ _ _ _ _|   _
--  |    __)||  |__)/--|_| (_(_||_|/_
--                     |

require "ISUI/ISPanel"

local SEGMENTOS = {} -- geometria e cores compartilhadas pelas três rodas

for i = 0, 35 do
    local inicio = i * math.pi / 18
    local fim = (i + 1) * math.pi / 18
    local meio = (inicio + fim) / 2
    SEGMENTOS[#SEGMENTOS + 1] = {
        x1 = math.cos(inicio), y1 = -math.sin(inicio),
        x2 = math.cos(fim), y2 = -math.sin(fim),
        r = 0.55 + 0.45 * math.cos(meio),
        g = 0.55 + 0.45 * math.cos(meio - math.pi * 2 / 3),
        b = 0.55 + 0.45 * math.cos(meio + math.pi * 2 / 3)
    }
end

SMBShadowFotoRoda = ISPanel:derive("SMBShadowFotoRoda")

function SMBShadowFotoRoda:new(x, y, lado, alvo, zona, angulo, intensidade, alterou, soltou)
    local o = ISPanel.new(self, x, y, lado, lado)
    o:noBackground()
    o.centro = lado / 2
    o.raio = o.centro - 6
    o.alvo = alvo
    o.zona = zona
    o.faixaAngulo = angulo
    o.faixaIntensidade = intensidade
    o.alterou = alterou
    o.soltou = soltou
    o:smbValor(0, 0)
    return o
end

function SMBShadowFotoRoda:smbValor(angulo, intensidade)
    self.angulo = angulo
    self.intensidade = intensidade
    local rad = math.rad(angulo)
    local distancia = self.raio * intensidade / self.faixaIntensidade.maximo
    self.marcadorX = self.centro + math.cos(rad) * distancia
    self.marcadorY = self.centro - math.sin(rad) * distancia
end

function SMBShadowFotoRoda:smbPosicao(x, y)
    local dx = x - self.centro
    local dy = self.centro - y
    local distancia = math.sqrt(dx * dx + dy * dy)
    local forca = math.min(distancia / self.raio, 1) * self.faixaIntensidade.maximo
    local passo = self.faixaIntensidade.passo
    local intensidade = math.min(math.floor(forca / passo + 0.5) * passo, self.faixaIntensidade.maximo)
    local angulo = self.faixaAngulo.neutro
    if intensidade > 0 then
        local graus = (math.deg(math.atan2(dy, dx)) + 360) % 360
        local passoAngulo = self.faixaAngulo.passo
        angulo = (math.floor(graus / passoAngulo + 0.5) * passoAngulo) % 360
    end
    if angulo ~= self.angulo or intensidade ~= self.intensidade then
        self.alterou(self.alvo, self.zona, angulo, intensidade)
    end
end

function SMBShadowFotoRoda:onMouseDown(x, y)
    if not self:getIsVisible() then
        return
    end
    local dx, dy = x - self.centro, y - self.centro
    if dx * dx + dy * dy > (self.raio + 3) ^ 2 then
        return true
    end
    self.arrastando = true
    self:setCapture(true)
    self:smbPosicao(x, y)
    return true
end

function SMBShadowFotoRoda:onMouseMove(dx, dy)
    if self.arrastando then
        self:smbPosicao(self:getMouseX(), self:getMouseY())
        return true
    end
end

function SMBShadowFotoRoda:onMouseMoveOutside(dx, dy)
    return self:onMouseMove(dx, dy)
end

function SMBShadowFotoRoda:smbSoltar()
    if self.arrastando then
        self.arrastando = false
        self:setCapture(false)
        self.soltou()
    end
end

function SMBShadowFotoRoda:onMouseUp(x, y)
    self:smbSoltar()
    return true
end

function SMBShadowFotoRoda:onMouseUpOutside(x, y)
    self:smbSoltar()
end

function SMBShadowFotoRoda:update()
    ISPanel.update(self)
    if self.arrastando then
        if not isMouseButtonDown(0) or not self:getIsVisible() then
            self:smbSoltar()
        else
            self:smbPosicao(self:getMouseX(), self:getMouseY())
        end
    end
end

function SMBShadowFotoRoda:render()
    local c = self.centro
    local raio = self.raio
    local dentro = raio - 5
    local cx, cy = self:getAbsoluteX() + c, self:getAbsoluteY() + c
    for _, setor in ipairs(SEGMENTOS) do
        local x1, y1 = cx + setor.x1 * dentro, cy + setor.y1 * dentro
        local x2, y2 = cx + setor.x2 * dentro, cy + setor.y2 * dentro
        self:drawTextureAllPoint(nil, x1, y1, cx + setor.x1 * raio, cy + setor.y1 * raio,
            cx + setor.x2 * raio, cy + setor.y2 * raio, x2, y2, setor.r, setor.g, setor.b, 1)
        self:drawTextureAllPoint(nil, cx, cy, x1, y1, x2, y2, cx, cy, setor.r, setor.g, setor.b, 0.20)
    end
    self:drawRect(c - 4, c, 9, 1, 0.55, 1, 1, 1)
    self:drawRect(c, c - 4, 1, 9, 0.55, 1, 1, 1)
    local x = math.floor(self.marcadorX + 0.5)
    local y = math.floor(self.marcadorY + 0.5)
    self:drawRectBorder(x - 5, y - 5, 11, 11, 1, 0, 0, 0)
    self:drawRectBorder(x - 4, y - 4, 9, 9, 1, 1, 1, 1)
end
