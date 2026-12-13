param(
    [Parameter(ValueFromRemainingArguments)]
    [string[]]$GradleArguments = @('assembleDebug')
)

$ErrorActionPreference = 'Stop'
$toolsPath = Join-Path $PSScriptRoot '.toolchain'
$portableJava = Get-ChildItem -LiteralPath (Join-Path $toolsPath 'jdk') -Directory -ErrorAction SilentlyContinue |
    Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin/java.exe') } |
    Select-Object -First 1
if ($portableJava) {
    $env:JAVA_HOME = $portableJava.FullName
}
$portableSdk = Join-Path $toolsPath 'android-sdk'
if (Test-Path -LiteralPath (Join-Path $portableSdk 'platforms/android-35/android.jar')) {
    $env:ANDROID_HOME = $portableSdk
    $env:ANDROID_SDK_ROOT = $portableSdk
}
$env:GRADLE_USER_HOME = Join-Path $toolsPath 'gradle-user'
$env:ANDROID_USER_HOME = Join-Path $toolsPath 'android-user'

$wrapper = Join-Path $PSScriptRoot 'gradlew.bat'
if (!(Test-Path -LiteralPath $wrapper)) {
    throw 'Gradle Wrapper is missing. Run setup-android-tools.ps1 first.'
}

& $wrapper --project-dir $PSScriptRoot --no-daemon @GradleArguments
exit $LASTEXITCODE
