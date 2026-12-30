param(
 [string]$Sdk=$env:ANDROID_HOME,
 [string]$Tools="$Sdk\build-tools\34.0.0",
 [string]$Platform="$Sdk\platforms\android-34\android.jar",
 [string]$Java=$env:JAVA_HOME,
 [string]$Keys="$env:USERPROFILE\.kinotv-sign"
)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
function Confirm-ToolExit {if($LASTEXITCODE -ne 0){throw "Tool failed ($LASTEXITCODE)"}}
foreach($file in "$Tools\aapt.exe","$Tools\lib\d8.jar","$Tools\lib\apksigner.jar","$Tools\zipalign.exe","$Java\bin\javac.exe",$Platform){
 if(!(Test-Path -LiteralPath $file)){throw "Missing $file"}
}
New-Item -ItemType Directory -Force -Path $Keys,out,dist | Out-Null
if(!(Test-Path out/jsoup.jar)){Invoke-WebRequest -UseBasicParsing https://repo.maven.apache.org/maven2/org/jsoup/jsoup/1.18.3/jsoup-1.18.3.jar -OutFile out/jsoup.jar}
if((Get-FileHash out/jsoup.jar).Hash -ne '5BE1CCD3228AE5FD6EED1BD6D827BAC2BC65B91C20E9957D16EA65F739F15302'){throw 'jsoup hash mismatch'}
$work=New-Item -ItemType Directory -Path (Join-Path out ([guid]::NewGuid().ToString()))
New-Item -ItemType Directory -Path "$work\classes" | Out-Null
$src=Get-ChildItem -File -Filter *.java | Select-Object -ExpandProperty FullName
& "$Java\bin\javac.exe" -encoding UTF-8 -source 8 -target 8 -classpath "$Platform;out\jsoup.jar" -d "$work\classes" $src
Confirm-ToolExit
& "$Java\bin\jar.exe" cf "$work\compiled.jar" -C "$work\classes" .
Confirm-ToolExit
& "$Java\bin\java.exe" -cp "$Tools\lib\d8.jar" com.android.tools.r8.D8 --min-api 33 --lib $Platform --output $work.FullName "$work\compiled.jar" out/jsoup.jar
Confirm-ToolExit
& "$Tools\aapt.exe" package -f -M AndroidManifest.xml -S res -A assets -I $Platform -F "$work\base.apk"
Confirm-ToolExit
Push-Location $work.FullName
try{& "$Tools\aapt.exe" add base.apk classes.dex
Confirm-ToolExit}finally{Pop-Location}
& "$Tools\zipalign.exe" -f 4 "$work\base.apk" "$work\aligned.apk"
Confirm-ToolExit
if(!(Test-Path "$Keys\release.jks")){
 if(Test-Path "$Keys\sign.txt"){throw 'Check existing signing directory'}
 [guid]::NewGuid().ToString() | Set-Content "$Keys\sign.txt" -Encoding ASCII
 & "$Java\bin\keytool.exe" -genkeypair -keystore "$Keys\release.jks" -alias release -storepass:file "$Keys\sign.txt" -keyalg RSA -validity 9000 -dname CN=KinoTV
 Confirm-ToolExit
}
& "$Java\bin\java.exe" -jar "$Tools\lib\apksigner.jar" sign --ks "$Keys\release.jks" --ks-pass "file:$Keys\sign.txt" --out dist/KinoTV.apk "$work\aligned.apk"
Confirm-ToolExit
& "$Java\bin\java.exe" -jar "$Tools\lib\apksigner.jar" verify --print-certs dist/KinoTV.apk
Confirm-ToolExit
(Get-FileHash dist/KinoTV.apk).Hash.ToLower()+'  KinoTV.apk' | Set-Content dist/SHA256SUMS -Encoding ASCII

