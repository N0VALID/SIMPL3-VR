param(
 [Parameter(Mandatory=$true)][string]$Key,
 [string]$Gradle = "gradle",
 [string]$Tools = "$env:ANDROID_HOME\build-tools\35.0.1"
)
$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
if(!$env:SIMPL3_PASS){throw "Set SIMPL3_PASS for the signing key"}
& $Gradle --console plain --max-workers=4 assembleRelease
if($LASTEXITCODE -ne 0){throw "Gradle build failed"}
$apk=(Get-Item "build/outputs/apk/release/*-unsigned.apk").FullName
$signer="$Tools\lib\apksigner.jar"
& "$env:JAVA_HOME\bin\java.exe" -jar $signer sign --ks $Key --ks-pass env:SIMPL3_PASS --out build/SIMPL3-VR.apk $apk
if($LASTEXITCODE -ne 0){throw "Signing failed"}
& "$env:JAVA_HOME\bin\java.exe" -jar $signer verify --verbose --print-certs build/SIMPL3-VR.apk
if($LASTEXITCODE -ne 0){throw "Signature verification failed"}
