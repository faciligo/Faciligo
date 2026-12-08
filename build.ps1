<#
  Compile une appli dans Docker (aucune installation d'Android Studio nécessaire).
  Usage :  .\build.ps1 decodeme                -> APK de debug dans .\decodeme\out\
           .\build.ps1 spotthetrap test        -> tests unitaires (du module commun aussi)
           .\build.ps1 decodeme release        -> bundle Play Store + APK signés, copiés dans out\
#>
param(
    [Parameter(Mandatory = $true)][ValidateSet("decodeme", "spotthetrap")][string]$Appli,
    [string]$Task = "assembleDebug"
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$nom = @{ decodeme = "DecodeMe"; spotthetrap = "SpotTheTrap" }[$Appli]

$taches = switch ($Task) {
    "test"    { @(":commun:testDebugUnitTest", ":${Appli}:testDebugUnitTest") }
    "release" { @(":${Appli}:bundleRelease", ":${Appli}:assembleRelease") }
    default   { @(":${Appli}:$Task") }
}

docker build -f "$root\Dockerfile.build" -t faciligo-build "$root"
if ($LASTEXITCODE -ne 0) { throw "Construction de l'image échouée" }

docker run --rm `
  -v "${root}:/project" `
  -v "faciligo-gradle-cache:/gradle-cache" `
  faciligo-build gradle --no-daemon @taches
if ($LASTEXITCODE -ne 0) { throw "Gradle a échoué" }

$sortie = "$root\$Appli\build\outputs"
$out = "$root\$Appli\out"
New-Item -ItemType Directory -Force -Path $out | Out-Null
if ($Task -eq "assembleDebug") {
    Copy-Item "$sortie\apk\debug\$Appli-debug.apk" "$out\$nom-debug.apk" -Force
    Write-Host "APK prêt : $out\$nom-debug.apk"
}
if ($Task -eq "release") {
    $version = (Select-String -Path "$root\$Appli\build.gradle.kts" -Pattern 'versionName = "(.+)"').Matches[0].Groups[1].Value
    Copy-Item "$sortie\bundle\release\$Appli-release.aab" "$out\$nom-$version-release.aab" -Force
    Copy-Item "$sortie\apk\release\$Appli-release.apk" "$out\$nom-$version.apk" -Force
    Write-Host "Prêt : $out\$nom-$version-release.aab"
}
