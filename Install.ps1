param([Parameter(Mandatory=$true)][string]$Serial,[string]$Adb="adb.exe",[switch]$SetHome)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
function Invoke-Box {
 $reply=& $Adb -s $Serial @args
 if($LASTEXITCODE -ne 0){throw "adb failed. Check the TV pairing and adb devices."}
 return ($reply -join " ").Trim()
}
if((Get-FileHash dist/KinoTV.apk).Hash -ne (Get-Content dist/SHA256SUMS -Raw).Split(' ')[0]){throw 'SHA-256 mismatch'}
if((Invoke-Box get-state) -ne 'device'){throw 'Not connected'}
if([int](Invoke-Box shell getprop ro.build.version.sdk) -lt 33){throw 'Android TV 13+ required'}
$current=Invoke-Box shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
Write-Output "Previous HOME: $current"
$installed=Invoke-Box install -r dist/KinoTV.apk
if($installed -notmatch 'Success'){throw $installed}
$launch=Invoke-Box shell am start -W -n app.kinotv.sky/.Home
if($launch -notmatch 'Status: ok'){throw $launch}
if($SetHome){
 if($current -notmatch '([a-zA-Z0-9._]+/[a-zA-Z0-9._]+)$'){throw "No previous HOME found. Keeping system settings."}
 $old=$Matches[1]
 if($old -like 'app.kinotv.sky/*'){return}
 if($old -like 'android/*'){throw 'Choose the default launcher on the TV first.'}
 New-Item -ItemType Directory -Force out | Out-Null
 $old | Set-Content out/previous-home.txt -Encoding ASCII
 $change=Invoke-Box shell cmd package set-home-activity app.kinotv.sky/.Home
 Write-Output $change
 Write-Output "Restore with adb -s $Serial shell cmd package set-home-activity $old"
}
Write-Output "Installed. No platform packages were disabled."

