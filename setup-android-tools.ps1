param([switch]$AcceptAndroidSdkLicense)

$ErrorActionPreference = 'Stop'
$toolsPath = Join-Path $PSScriptRoot '.toolchain'
$downloads = Join-Path $toolsPath 'downloads'
$androidSdk = Join-Path $toolsPath 'android-sdk'
$javaRoot = Join-Path $toolsPath 'jdk'
New-Item -ItemType Directory -Force -Path $downloads, $androidSdk, $javaRoot | Out-Null

function Receive-ToolFile([string]$Url, [string]$Destination, [string]$Sha256 = '') {
    if (Test-Path -LiteralPath $Destination) {
        if (!$Sha256 -or (Get-FileHash -LiteralPath $Destination).Hash -eq $Sha256) { return }
    }
    $partial = "$Destination.download"
    & curl.exe --fail --silent --show-error --location --retry 2 --connect-timeout 20 --max-time 240 --output $partial $Url
    if ($LASTEXITCODE -ne 0) { throw "Download failed for $Url (curl exit $LASTEXITCODE)." }
    if ($Sha256 -and (Get-FileHash -LiteralPath $partial).Hash -ne $Sha256) { throw "SHA-256 verification failed for $Url." }
    Move-Item -LiteralPath $partial -Destination $Destination -Force
}

$javaDirectory = Get-ChildItem -LiteralPath $javaRoot -Directory |
    Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin/javac.exe') } |
    Select-Object -First 1
if (!$javaDirectory) {
    $javaUrl = 'https://aka.ms/download-jdk/microsoft-jdk-17-windows-x64.zip'
    $javaZip = Join-Path $downloads 'microsoft-jdk-17-windows-x64.zip'
    $javaChecksum = Join-Path $downloads 'microsoft-jdk-17-windows-x64.sha256'
    Receive-ToolFile "$javaUrl.sha256sum.txt" $javaChecksum
    $sha256 = ((Get-Content -Raw -LiteralPath $javaChecksum).Trim() -split '\s+')[0]
    if ($sha256 -notmatch '^[0-9a-fA-F]{64}$') { throw 'Microsoft JDK checksum is invalid.' }
    Receive-ToolFile $javaUrl $javaZip $sha256
    Expand-Archive -LiteralPath $javaZip -DestinationPath $javaRoot -Force
    $javaDirectory = Get-ChildItem -LiteralPath $javaRoot -Directory |
        Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin/javac.exe') } |
        Select-Object -First 1
    if (!$javaDirectory) { throw 'Microsoft JDK archive did not contain bin/javac.exe.' }
}
$env:JAVA_HOME = $javaDirectory.FullName
$env:ANDROID_HOME = $androidSdk
$env:ANDROID_SDK_ROOT = $androidSdk
$env:ANDROID_USER_HOME = Join-Path $toolsPath 'android-user'
$env:GRADLE_USER_HOME = Join-Path $toolsPath 'gradle-user'

$wrapperRoot = 'https://raw.githubusercontent.com/gradle/gradle/v8.11.1'
Receive-ToolFile "$wrapperRoot/gradlew" (Join-Path $PSScriptRoot 'gradlew')
Receive-ToolFile "$wrapperRoot/gradlew.bat" (Join-Path $PSScriptRoot 'gradlew.bat')
Receive-ToolFile "$wrapperRoot/gradle/wrapper/gradle-wrapper.jar" (Join-Path $PSScriptRoot 'gradle/wrapper/gradle-wrapper.jar') '2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046'

$cmdline = Join-Path $androidSdk 'cmdline-tools/latest'
$sdkManager = Join-Path $cmdline 'bin/sdkmanager.bat'
if (!(Test-Path -LiteralPath $sdkManager)) {
    $toolsZip = Join-Path $downloads 'commandlinetools-win-15859902_latest.zip'
    Receive-ToolFile 'https://dl.google.com/android/repository/commandlinetools-win-15859902_latest.zip' $toolsZip '90ae805d20434428bffcb699c290860f19bb5f66a67e6b330067e3de801fb04a'
    $expanded = Join-Path $toolsPath 'cmdline-extract'
    Expand-Archive -LiteralPath $toolsZip -DestinationPath $expanded -Force
    New-Item -ItemType Directory -Force -Path $cmdline | Out-Null
    Get-ChildItem -LiteralPath (Join-Path $expanded 'cmdline-tools') -Force |
        Copy-Item -Destination $cmdline -Recurse -Force
}

$sdkPackages = [ordered]@{
    'platforms;android-35' = 'platforms/android-35/android.jar'
    'build-tools;35.0.0' = 'build-tools/35.0.0/aapt2.exe'
    'platform-tools' = 'platform-tools/adb.exe'
}
$missingPackages = @($sdkPackages.Keys | Where-Object { !(Test-Path -LiteralPath (Join-Path $androidSdk $sdkPackages[$_])) })
if ($missingPackages.Count -gt 0) {
    if ($AcceptAndroidSdkLicense) {
        @('y') * 20 | & $sdkManager "--sdk_root=$androidSdk" --install @missingPackages
    } else {
        & $sdkManager "--sdk_root=$androidSdk" --install @missingPackages
    }
    if ($LASTEXITCODE -ne 0 -or ($missingPackages | Where-Object { !(Test-Path -LiteralPath (Join-Path $androidSdk $sdkPackages[$_])) })) {
        throw 'Android SDK packages were not installed. Review the sdkmanager output and license prompts.'
    }
}

& (Join-Path $PSScriptRoot 'gradlew.bat') --version
if ($LASTEXITCODE -ne 0) { throw 'Gradle Wrapper verification failed.' }
