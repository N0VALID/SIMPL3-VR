param(
 [string]$Tools = "$env:ANDROID_HOME\build-tools\35.0.1",
 [string]$Platform = "$env:ANDROID_HOME\platforms\android-35",
 [Parameter(Mandatory=$true)][string]$Key
)
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
function Invoke-BuildStep($exe) {
 & $exe @args
 if($LASTEXITCODE -ne 0){throw "$exe failed"}
}
if(!$env:SIMPL3_PASS){throw "Set SIMPL3_PASS for the signing key"}
$jar = "$Platform\android.jar"
$java = "$env:JAVA_HOME\bin"
New-Item -Force -ItemType Directory build,build/classes | Out-Null
Invoke-BuildStep "$Tools\aapt2.exe" compile --dir res -o build/res.zip
Invoke-BuildStep "$Tools\aapt2.exe" link -I $jar --manifest AndroidManifest.xml -o build/base.apk build/res.zip
Invoke-BuildStep "$java\javac.exe" -encoding UTF-8 -source 8 -target 8 -bootclasspath "$jar;$Tools\core-lambda-stubs.jar" -d build/classes src/*.java
Invoke-BuildStep "$java\jar.exe" cf build/app.jar -C build/classes .
Invoke-BuildStep "$java\java.exe" -cp "$Tools\lib\d8.jar" com.android.tools.r8.D8 --min-api 29 --lib $jar --output build build/app.jar
Invoke-BuildStep "$java\jar.exe" uf build/base.apk -C build classes.dex
Invoke-BuildStep "$Tools\zipalign.exe" -f 4 build/base.apk build/aligned.apk
Invoke-BuildStep "$java\java.exe" -jar "$Tools\lib\apksigner.jar" sign --ks $Key --ks-pass env:SIMPL3_PASS --out build/SIMPL3-VR.apk build/aligned.apk
Invoke-BuildStep "$java\java.exe" -jar "$Tools\lib\apksigner.jar" verify --verbose build/SIMPL3-VR.apk
