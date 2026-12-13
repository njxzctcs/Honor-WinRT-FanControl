$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$tools=Join-Path $env:ANDROID_HOME 'build-tools\34.0.0'
$android=Join-Path $env:ANDROID_HOME 'platforms\android-34-ext12\android.jar'
if(!(Test-Path $android)){$android=Join-Path $env:ANDROID_HOME 'platforms\android-34\android.jar'}
function Invoke-BuildTool([string]$program, [string[]]$arguments){
    & $program @arguments
    if ($LASTEXITCODE -ne 0) {throw "$program failed"}
}
$main='app/src/main'
$target='build'
New-Item -ItemType Directory -Force "$target/classes","$target/dex","$target/test" | Out-Null
$files=(Get-ChildItem "$main/java" -Filter '*.java' -Recurse).FullName
Invoke-BuildTool 'javac' (@('--release','8','-encoding','UTF-8','-classpath',$android,'-d',"$target/classes")+$files)
Invoke-BuildTool 'javac' @('-encoding','UTF-8','-cp',"$target/classes",'-d',"$target/test",'Test.java')
Invoke-BuildTool 'java' @('-cp',"$target/classes;$target/test",'local.winrt.fancurve.Test')
Invoke-BuildTool 'jar' @('cf',"$target/classes.jar",'-C',"$target/classes",'.')
Invoke-BuildTool "$tools/d8.bat" @('--lib',$android,'--min-api','30','--output',"$target/dex","$target/classes.jar")
Invoke-BuildTool "$tools/aapt.exe" @('package','-f','-M',"$main/AndroidManifest.xml",'-S',"$main/res",'-I',$android,'-F',"$target/raw.apk","$target/dex")
Invoke-BuildTool "$tools/zipalign.exe" @('-f','4',"$target/raw.apk","$target/aligned.apk")
if(!(Test-Path 'fan.p12')){
    [guid]::NewGuid().ToString('N') | Set-Content -Encoding ascii 'keypass.txt'
    Invoke-BuildTool 'keytool' @('-genkeypair','-keystore','fan.p12','-storepass:file','keypass.txt','-alias','curve','-keyalg','RSA','-keysize','3072','-validity','10000','-dname','CN=Local Fan Curve')
}
Invoke-BuildTool "$tools/apksigner.bat" @('sign','--ks','fan.p12','--ks-pass','file:keypass.txt','--out',"$target/FanCurve.apk","$target/aligned.apk")
Invoke-BuildTool "$tools/apksigner.bat" @('verify','--verbose',"$target/FanCurve.apk")
