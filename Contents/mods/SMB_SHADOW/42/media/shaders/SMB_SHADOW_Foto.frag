#version 330

uniform sampler2D uCena;
uniform sampler1D uCurvas;
uniform sampler3D uTabela;
uniform int uTemCurvas;
uniform int uTemHsl;
uniform vec3 uHsl[8];
uniform float uLutForca;
uniform vec3 uDominioMin;
uniform vec3 uDominioMax;
uniform float uLutLado;
uniform float uDivisao;
uniform vec4 uDivSombra;
uniform vec4 uDivRealce;
uniform vec3 uCriativo;
uniform ivec2 uOrigem;
uniform vec4 uCor;
uniform vec4 uTons;
uniform vec3 uAjustes;
uniform vec4 uLift;
uniform vec4 uGamma;
uniform vec4 uGain;
uniform vec2 uForcaEfeitos;
uniform vec2 uEscalaTela;
uniform vec2 uMeiaTela;
uniform vec2 uRaiosVinheta;
uniform float uDensidadeGrao;
const vec3 PESOS_LUMINANCIA = vec3(0.2126, 0.7152, 0.0722);
out vec4 corSaida;

vec3 linearizar(vec3 cor)
{
    return mix(pow((cor + 0.055) / 1.055, vec3(2.4)), cor / 12.92, lessThanEqual(cor, vec3(0.04045)));
}

vec3 codificar(vec3 cor)
{
    cor = clamp(cor, 0.0, 1.0);
    return mix(1.055 * pow(cor, vec3(1.0 / 2.4)) - 0.055, cor * 12.92,
            lessThanEqual(cor, vec3(0.0031308)));
}

vec3 ajustarTons(vec3 cor)
{
    if (uTons.x != 0.0 || uTons.y != 0.0) {
        float luma = dot(cor, PESOS_LUMINANCIA);
        float faixa = clamp(luma, 0.0, 1.0);
        float pesoRealces = (1.0 - faixa) * smoothstep(0.18, 0.85, faixa);
        float pesoSombras = faixa * (1.0 - smoothstep(0.0, 0.32, faixa));
        float delta = uTons.x * 0.55 * pesoRealces + uTons.y * 0.70 * pesoSombras;
        cor *= 1.0 + delta / max(luma, 0.000001);
    }
    if (uTons.z != 0.0 || uTons.w != 0.0) {
        float branco = 1.0 - uTons.z * 0.18;
        float preto = -uTons.w * 0.035;
        cor = (cor - preto) / (branco - preto);
    }
    return cor;
}

vec3 ajustarRodas(vec3 cor)
{
    float luma = clamp(dot(cor, PESOS_LUMINANCIA), 0.0, 1.0);
    float tom = sqrt(luma);
    float sombras = 1.0 - smoothstep(0.15, 0.50, tom);
    float realces = smoothstep(0.50, 0.90, tom);
    float meios = 1.0 - sombras - realces;
    vec3 corRodas = sombras * uLift.rgb + meios * uGamma.rgb + realces * uGain.rgb;
    float luminosidade = sombras * uLift.a * 0.08 + meios * uGamma.a * 0.20 + realces * uGain.a * 0.28;
    return cor + corRodas * (tom * 0.24) + luminosidade * (luminosidade >= 0.0 ? 1.0 - luma : tom);
}

float ruidoGrao(uvec2 bloco)
{
    uint amostra = bloco.x * 0x9e3779b9u ^ bloco.y * 0x85ebca6bu;
    amostra ^= amostra >> 13u;
    amostra *= 0xc2b2ae35u;
    amostra ^= amostra >> 16u;
    amostra *= 0x9e3779b9u;
    amostra ^= amostra >> 13u;
    return (float(amostra & 0xffffu) - float(amostra >> 16u)) / 65535.0;
}

vec3 aplicarGrao(vec3 imagem, vec2 tela)
{
    float luminancia = dot(imagem, PESOS_LUMINANCIA);
    float meiosTons = 4.0 * luminancia * (1.0 - luminancia);
    float margemEscura = min(imagem.r, min(imagem.g, imagem.b));
    float margemClara = 1.0 - max(imagem.r, max(imagem.g, imagem.b));
    float amplitude = min(0.05 * uForcaEfeitos.y * meiosTons, min(margemEscura, margemClara));
    return imagem + amplitude * ruidoGrao(uvec2(tela * uDensidadeGrao));
}

float posicaoCurva(float x)
{
    return (clamp(x, 0.0, 1.0) * 512.0 + 0.5) / 513.0;
}

vec3 aplicarCurvas(vec3 rgb)
{
    vec3 mestre = vec3(texture(uCurvas, posicaoCurva(rgb.r)).r,
            texture(uCurvas, posicaoCurva(rgb.g)).r, texture(uCurvas, posicaoCurva(rgb.b)).r);
    return vec3(texture(uCurvas, posicaoCurva(mestre.r)).g,
            texture(uCurvas, posicaoCurva(mestre.g)).b, texture(uCurvas, posicaoCurva(mestre.b)).a);
}

vec3 aplicarHsl(vec3 rgb)
{
    float maximo = max(rgb.r, max(rgb.g, rgb.b));
    float minimo = min(rgb.r, min(rgb.g, rgb.b));
    float croma = maximo - minimo;
    if (croma <= 0.000001) {
        return rgb;
    }
    float luma = (maximo + minimo) * 0.5;
    float saturacao = croma / max(0.000001, 1.0 - abs(2.0 * luma - 1.0));
    float matiz;
    if (maximo == rgb.r) {
        matiz = (rgb.g - rgb.b) / croma;
    } else if (maximo == rgb.g) {
        matiz = 2.0 + (rgb.b - rgb.r) / croma;
    } else {
        matiz = 4.0 + (rgb.r - rgb.g) / croma;
    }
    matiz = mod(matiz * 60.0, 360.0);
    const float centros[9] = float[9](0.0, 32.0, 60.0, 120.0, 180.0, 240.0, 282.0, 320.0, 360.0);
    int banda = 0;
    for (int i = 1; i < 8 && matiz >= centros[i]; i++) {
        banda = i;
    }
    vec3 ajuste = mix(uHsl[banda], uHsl[(banda + 1) % 8], smoothstep(centros[banda], centros[banda + 1], matiz));
    float forca = smoothstep(0.0, 0.18, croma);
    matiz = fract((matiz + 60.0 * ajuste.x * forca) / 360.0);
    saturacao = clamp(saturacao * (1.0 + ajuste.y * forca), 0.0, 1.0);
    luma = clamp(luma + 0.22 * ajuste.z * forca * (1.0 - abs(2.0 * luma - 1.0)), 0.0, 1.0);
    vec3 componentes = clamp(abs(fract(vec3(matiz) + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return luma + (componentes - 0.5) * saturacao * (1.0 - abs(2.0 * luma - 1.0));
}

vec3 aplicarCriativo(vec3 cor)
{
    if (uDivSombra != vec4(0.0) || uDivRealce != vec4(0.0)) {
        float luma = sqrt(clamp(dot(cor, PESOS_LUMINANCIA), 0.0, 1.0));
        float centro = 0.50 + uCriativo.x * 0.32;
        float claro = smoothstep(centro - 0.17, centro + 0.17, luma);
        cor += mix(uDivSombra.rgb, uDivRealce.rgb, claro) * (luma * (1.0 - luma) * 0.28);
    }
    if (uCriativo.y > 0.0) {
        cor = mix(cor, cor * 0.88 + 0.022, uCriativo.y);
    }
    return cor;
}

vec3 aplicarTabela(vec3 imagem)
{
    if (uLutForca == 0.0) {
        return imagem;
    }
    vec3 uvw = clamp((imagem - uDominioMin) / (uDominioMax - uDominioMin), 0.0, 1.0);
    uvw = (uvw * (uLutLado - 1.0) + 0.5) / uLutLado;
    return mix(imagem, texture(uTabela, uvw).rgb, uLutForca);
}

void main()
{
    vec2 posicao = gl_FragCoord.xy - vec2(uOrigem);
    vec4 fonte = texelFetch(uCena, ivec2(posicao), 0);
    if (posicao.x < uDivisao) {
        corSaida = fonte;
        return;
    }
    bool rodas = uLift != vec4(0.0) || uGamma != vec4(0.0) || uGain != vec4(0.0);
    bool criativo = uDivSombra != vec4(0.0) || uDivRealce != vec4(0.0) || uCriativo.y != 0.0;
    if (!rodas && !criativo && uTemCurvas == 0 && uTemHsl == 0 && uLutForca == 0.0 && uCriativo.z == 0.0
            && uForcaEfeitos == vec2(0.0) && all(equal(uCor, vec4(0.0)))
            && all(equal(uTons, vec4(0.0))) && uAjustes.yz == vec2(0.0)) {
        corSaida = fonte;
        return;
    }
    vec3 cor = linearizar(fonte.rgb) * exp2(uCor.x);
    cor = (cor - uAjustes.x) * exp2(uCor.y) + uAjustes.x;
    cor = ajustarTons(cor);
    cor *= exp2(vec3(0.35, 0.0, -0.35) * uCor.z);
    if (uAjustes.y != 0.0) {
        cor *= exp2(vec3(0.12, -0.24, 0.12) * uAjustes.y);
    }
    float luminancia = dot(cor, PESOS_LUMINANCIA);
    float saturacao = 1.0 + uCor.w;
    if (uAjustes.z != 0.0) {
        float canalMaximo = max(cor.r, max(cor.g, cor.b));
        float canalMinimo = min(cor.r, min(cor.g, cor.b));
        float croma = clamp((canalMaximo - canalMinimo) / max(canalMaximo, 0.000001), 0.0, 1.0);
        saturacao *= 1.0 + uAjustes.z * (1.0 - croma);
    }
    cor = mix(vec3(luminancia), cor, saturacao);
    if (rodas) {
        cor = ajustarRodas(cor);
    }
    if (uTemCurvas != 0 || uTemHsl != 0) {
        vec3 ajustada = codificar(cor);
        if (uTemCurvas != 0) {
            ajustada = aplicarCurvas(ajustada);
        }
        if (uTemHsl != 0) {
            ajustada = aplicarHsl(ajustada);
        }
        cor = linearizar(ajustada);
    }
    if (criativo) {
        cor = aplicarCriativo(cor);
    }
    vec2 tela = posicao * uEscalaTela;
    if (uForcaEfeitos.x != 0.0) {
        float raio = length(tela - uMeiaTela);
        float borda = smoothstep(uRaiosVinheta.x, uRaiosVinheta.y, raio);
        cor *= 1.0 - 0.75 * uForcaEfeitos.x * borda;
    }
    vec3 imagem = codificar(cor);
    if (uForcaEfeitos.y != 0.0) {
        imagem = aplicarGrao(imagem, tela);
    }
    imagem = clamp(aplicarTabela(imagem), 0.0, 1.0);
    if (uCriativo.z != 0.0) {
        imagem += ruidoGrao(uvec2(tela) + uvec2(173u, 349u)) * (0.85 / 255.0);
    }
    corSaida = vec4(imagem, fonte.a);
}
