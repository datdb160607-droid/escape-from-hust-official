# Builds the game and runs the regression bots and menu tests.
# Run from anywhere: .\tools\run-tests.ps1   (screenshots go to build\test-output)
# The menu tests (FlowTest*) open a real window for a moment, so they need a desktop session.
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$tools = Join-Path (Split-Path -Parent $root) "tools"
# The portable JDK next to the project if there is one, else JAVA_HOME, else whatever java is on PATH.
$portable = if (Test-Path $tools) { Get-ChildItem $tools -Directory -Filter "jdk-*" | Select-Object -First 1 }
if ($portable) { $jdk = Join-Path $portable.FullName "bin" }
elseif ($env:JAVA_HOME) { $jdk = Join-Path $env:JAVA_HOME "bin" }
else { $jdk = Split-Path -Parent (Get-Command javac).Source }
$javac = Join-Path $jdk "javac"; $java = Join-Path $jdk "java"
Set-Location $root

$classes = "build\test-classes"; $out = "build\test-output"
if (Test-Path $classes) { Remove-Item -Recurse -Force $classes }
New-Item -ItemType Directory -Force $classes, $out | Out-Null
& $javac -encoding UTF-8 -d $classes (Get-ChildItem src, tests -Recurse -Filter *.java).FullName
if ($LASTEXITCODE -ne 0) { throw "compile failed" }

$headless = "-Djava.awt.headless=true"
$runs = @(
    @("FlowTest", $false, $out), @("FlowTest2", $false, $out), @("FlowTest3", $false, $out),
    @("TutorialBot", $true), @("CombatBot", $true), @("CombatBot3", $true),
    @("L2Physics", $true), @("L3Physics", $true), @("CageTest", $true, $out),
    @("SnakeTest", $true, $out), @("CradleTest", $true, $out), @("CasioTest", $true, $out), @("GoatBot", $true, "practice"), @("TreeTest", $true, $out), @("SpecialMovesTest", $true, $out)
)
foreach ($r in $runs) {
    $name = $r[0]; $runArgs = @(); if ($r[1]) { $runArgs += $headless }
    $runArgs += @("-cp", $classes, $name)
    if ($r.Count -gt 2) { $runArgs += $r[2..($r.Count - 1)] }
    Write-Host "== $name" -ForegroundColor Cyan
    $lines = & $java @runArgs 2>&1 | ForEach-Object { "$_" }
    if ($name -like "FlowTest*") { $lines | Where-Object { $_ -match "^(PASS|FAIL)" } }
    else { $lines | Select-Object -Last 3 }
}