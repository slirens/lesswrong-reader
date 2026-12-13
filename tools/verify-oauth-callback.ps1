$ErrorActionPreference = 'Stop'
$readerRoot = Split-Path -Parent $PSScriptRoot
$jdk = Get-ChildItem -LiteralPath (Join-Path $readerRoot '.toolchain/jdk') -Directory |
    Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin/javac.exe') } |
    Select-Object -First 1
if (-not $jdk) { throw 'Run setup-android-tools.ps1 to install the local JDK.' }

$androidJar = Join-Path $readerRoot '.toolchain/android-sdk/platforms/android-35/android.jar'
if (-not (Test-Path -LiteralPath $androidJar)) { throw 'The local Android 35 API jar is missing.' }

$testSource = Join-Path $PSScriptRoot 'oauth-callback-test'
$appSource = Join-Path $readerRoot 'app/src/main/java'
$appClasses = Join-Path $readerRoot 'app/build/intermediates/javac/debug/compileDebugJavaWithJavac/classes'
$appResources = Join-Path $readerRoot 'app/build/intermediates/compile_and_runtime_not_namespaced_r_class_jar/debug/processDebugResources/R.jar'
if (-not (Test-Path -LiteralPath $appResources)) { throw 'Build the Android debug APK before running the OAuth callback regression.' }
$classOutput = Join-Path ([System.IO.Path]::GetTempPath()) ('lesswrong-reader-oauth-' + [Guid]::NewGuid().ToString('N'))
[System.IO.Directory]::CreateDirectory($classOutput) | Out-Null

try {
    $samples = @(Get-ChildItem -LiteralPath $testSource -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName })
    $client = Join-Path $appSource 'com/lesswrongreader/ChatGptClient.java'
    $launcher = Join-Path $appSource 'com/lesswrongreader/CustomTabLauncher.java'
    $compileClasspath = @($androidJar, $appClasses, $appResources) -join [System.IO.Path]::PathSeparator
    $javac = Join-Path $jdk.FullName 'bin/javac.exe'
    & $javac -encoding UTF-8 -classpath $compileClasspath -sourcepath $classOutput -d $classOutput $client $launcher
    if ($LASTEXITCODE -ne 0) { throw 'Could not compile the current Android OAuth client.' }

    & $javac -encoding UTF-8 -d $classOutput @samples
    if ($LASTEXITCODE -ne 0) { throw 'Could not compile the offline OAuth callback test.' }

    $runtimeClasspath = @($classOutput, $androidJar, $appClasses) -join [System.IO.Path]::PathSeparator
    & (Join-Path $jdk.FullName 'bin/java.exe') -classpath $runtimeClasspath CallbackRegression
    if ($LASTEXITCODE -ne 0) { throw 'Offline OAuth callback regression failed.' }
} finally {
    # Only delete the fresh output directory created above, in the system temporary directory.
    $tempRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
    $resolvedOutput = [System.IO.Path]::GetFullPath($classOutput)
    if ([System.IO.Path]::GetDirectoryName($resolvedOutput).TrimEnd('\', '/') -eq $tempRoot.TrimEnd('\', '/') `
            -and [System.IO.Path]::GetFileName($resolvedOutput) -match '^lesswrong-reader-oauth-[0-9a-f]{32}$') {
        Remove-Item -LiteralPath $resolvedOutput -Recurse -Force
    }
}
