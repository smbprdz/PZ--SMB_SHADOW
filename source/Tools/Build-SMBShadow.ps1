param(
    [Parameter(Mandatory = $true)][string]$GameJar,
    [Parameter(Mandatory = $true)][string]$ZombieBuddyJar,
    [Parameter(Mandatory = $true)][string]$JdkRoot,
    [string]$OutputRoot = '',
    [string]$Version = '0.4.5'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$raiz = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
if ([string]::IsNullOrWhiteSpace($OutputRoot)) { $OutputRoot = Join-Path $raiz 'out' }
$Saida = $OutputRoot
$fonte = Join-Path $raiz 'source\Development\java\src'
$shaders = Join-Path $raiz 'Contents\mods\SMB_SHADOW\42\media\shaders'
$publicado = Join-Path $raiz 'Contents\mods\SMB_SHADOW\42\media\java\SMB_SHADOW.jar'
$jdk = Join-Path $JdkRoot 'bin'
$jogo = @{ jar = $GameJar; sha = '3C4A7C5F149D784758C6FB5F8FA85F3A21D572E38BC081400E89035F8120D287' }
$zombieBuddy = @{ jar = $ZombieBuddyJar; sha = 'EB79B9876332010733A8E0D7CE4FE0377846059A9E28859029E2A0FB449F6CF2' }
$proibidosNoJar = @('java/lang/instrument', 'Instrumentation', 'g_instrumentation', 'ClassFileTransformer', 'java/lang/classfile', 'objectweb/asm', 'retransformClasses')

function Get-Sha([string]$Caminho) {
    return (Get-FileHash -Algorithm SHA256 -LiteralPath $Caminho).Hash.ToUpperInvariant()
}

function Invoke-Ferramenta([string]$Exe, [string[]]$Argumentos) {
    $saidaFerramenta = & $Exe @Argumentos 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "$([IO.Path]::GetFileName($Exe)) falhou: $($saidaFerramenta -join [Environment]::NewLine)"
    }
    return $saidaFerramenta
}

if ((Get-Sha $jogo.jar) -ne $jogo.sha) { throw 'projectzomboid.jar is not the 42.22.2 build this jar was made with' }
if ((Get-Sha $zombieBuddy.jar) -ne $zombieBuddy.sha) { throw 'ZombieBuddy.jar is not the 2.3.4 build this jar was made with' }

$proibidos = @([char]0x2014, [char]0x2013, [char]0x2015)
$arquivosFonte = @(Get-ChildItem -LiteralPath $fonte -Recurse -Filter '*.java')
foreach ($f in $arquivosFonte) {
    $texto = [IO.File]::ReadAllText($f.FullName)
    if ($texto -match '(?m)//|/\*') { throw "comentario em $($f.Name)" }
    foreach ($c in $proibidos) { if ($texto.Contains($c)) { throw "travessao em $($f.Name)" } }
}
foreach ($f in @(Get-ChildItem -LiteralPath $shaders -File)) {
    $texto = [IO.File]::ReadAllText($f.FullName)
    foreach ($c in $proibidos) { if ($texto.Contains($c)) { throw "travessao em $($f.Name)" } }
}

if (Test-Path -LiteralPath $Saida) { Remove-Item -LiteralPath $Saida -Recurse -Force }
New-Item -ItemType Directory -Path $Saida | Out-Null
$listaFontes = Join-Path $Saida 'fontes.txt'
[IO.File]::WriteAllLines($listaFontes, [string[]]($arquivosFonte | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' }))

$a = Join-Path $Saida 'classes'
New-Item -ItemType Directory -Path $a | Out-Null
$cp = $jogo.jar + ';' + $zombieBuddy.jar
Invoke-Ferramenta (Join-Path $jdk 'javac.exe') @('-J-Xmx512m', '--release', '25', '-Xlint:all', '-Werror', '-encoding', 'UTF-8',
    '-cp', $cp, '-d', $a, "@$listaFontes") | Out-Null
$listaA = @(Get-ChildItem -LiteralPath $a -Recurse -File | ForEach-Object { $_.FullName.Substring($a.Length) } | Sort-Object)
foreach ($rel in $listaA) {
    $nome = [IO.Path]::GetFileName($rel)
    if ($nome -match '(Probe|Test|Agent|Premain|Prova)') { throw "classe de prova no jar: $rel" }
}

$entrada = @(Get-ChildItem -LiteralPath $a -Recurse -File | Where-Object { $_.Name -eq 'Main.class' } | ForEach-Object { $_.FullName.Substring($a.Length) })
if ($entrada.Count -ne 1 -or $entrada[0] -ne '\com\simbaproduz\shadow\Main.class') { throw "entrada do ZombieBuddy fora do pacote do mod: $($entrada -join ', ')" }
foreach ($rel in $listaA) {
    if ($rel -match 'SMBShadowModule|smbruntime|SMBShadowTransformador') { throw "classe fora da forma natural no jar: $rel" }
}
$patches = @($listaA | Where-Object { $_ -match '^\\com\\simbaproduz\\shadow\\SMBShadowPatch[A-Za-z]+\.class$' })
if ($patches.Count -ne 13) { throw "esperava 13 classes @Patch no pacote do mod, achei $($patches.Count)" }
$latin1 = [Text.Encoding]::GetEncoding(28591)
$achados = @()
foreach ($rel in $listaA) {
    if (-not $rel.EndsWith('.class')) { continue }
    $texto = $latin1.GetString([IO.File]::ReadAllBytes($a + $rel))
    foreach ($p in $proibidosNoJar) { if ($texto.Contains($p)) { $achados += "$rel=$p" } }
}
if ($achados.Count -gt 0) { throw "o jar usa o que a forma natural proibe: $($achados -join ', ')" }
Write-Output ("VARREDURA_NATURAL_PASS classes={0} patches={1} proibidos={2}" -f @($listaA | Where-Object { $_.EndsWith('.class') }).Count, $patches.Count, ($proibidosNoJar -join ','))

$recursos = Join-Path $a 'com\simbaproduz\shadow\shaders'
New-Item -ItemType Directory -Path $recursos | Out-Null
Get-ChildItem -LiteralPath $shaders -File | ForEach-Object { Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $recursos $_.Name) }

$manifesto = Join-Path $Saida 'MANIFEST.MF'
[IO.File]::WriteAllText($manifesto, "Manifest-Version: 1.0`r`nImplementation-Vendor-Id: com.simbaproduz`r`nImplementation-Title: SMB SHADOW`r`nImplementation-Version: $Version`r`n`r`n", [Text.UTF8Encoding]::new($false))
$jar1 = Join-Path $Saida 'SMB_SHADOW.1.jar'
$jar2 = Join-Path $Saida 'SMB_SHADOW.2.jar'
foreach ($j in @($jar1, $jar2)) {
    Invoke-Ferramenta (Join-Path $jdk 'jar.exe') @('--create', '--date=2026-01-01T00:00:02Z', '--file', $j, '--manifest', $manifesto, '-C', $a, '.') | Out-Null
}
if ((Get-Sha $jar1) -ne (Get-Sha $jar2)) { throw 'jar nao reprodutivel' }
$jar = Join-Path $Saida 'SMB_SHADOW.jar'
Move-Item -LiteralPath $jar1 -Destination $jar
Remove-Item -LiteralPath $jar2

$novo = Get-Sha $jar
$noContents = Get-Sha $publicado
Write-Output ("BUILD_SHADOW jar={0} sha256={1}" -f $jar, $novo)
Write-Output ("CONTENTS     jar={0} sha256={1}" -f $publicado, $noContents)
if ($novo -ne $noContents) { throw 'the built jar is NOT the same as the one in Contents' }
Write-Output 'SAME_AS_CONTENTS'
