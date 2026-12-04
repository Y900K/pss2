<#
.SYNOPSIS
    HR Handbook 2026 (Curved-Edge AMOLED) — Post-Export Automation Pipeline (PowerShell)
.EXAMPLE
    .\scripts\antigravity_pipeline.ps1 -Action all
    .\scripts\antigravity_pipeline.ps1 -Action test
    .\scripts\antigravity_pipeline.ps1 -Action apk
    .\scripts\antigravity_pipeline.ps1 -Action github -RepoUrl "https://github.com/Y900K/pss2.git"
    .\scripts\antigravity_pipeline.ps1 -Action usb
#>

param(
    [ValidateSet("prep", "test", "apk", "github", "usb", "all")]
    [string]$Action = "all",

    [string]$RepoUrl = ""
)

$ErrorActionPreference = "Stop"
$RootDir = Split-Path -Parent $PSScriptRoot
Set-Location $RootDir

$AppId = "com.aistudio.hrhandbook.reader"
$MainActivity = "com.aistudio.hrhandbook.reader/com.aistudio.hrhandbook.MainActivity"
$ApkSource = "app\build\outputs\apk\debug\app-debug.apk"
$ApkOutput = "HR-Handbook-2026-Universal.apk"
$DefaultRepoUrl = "https://github.com/Y900K/pss2.git"

function Write-Step([string]$Message) {
    Write-Host ""
    Write-Host "==================================================================" -ForegroundColor Cyan
    Write-Host "▶ $Message" -ForegroundColor Cyan
    Write-Host "==================================================================" -ForegroundColor Cyan
}

function Initialize-ToolchainEnv {
    if (-not $env:JAVA_HOME) {
        $jdk = Get-ChildItem "$env:LOCALAPPDATA\Programs\jdk-21\jdk-*", "C:\Program Files\Eclipse Adoptium\jdk-21*", "C:\Program Files\Java\jdk-21*" -Directory -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($jdk) {
            $env:JAVA_HOME = $jdk.FullName
            $env:PATH = "$($jdk.FullName)\bin;$env:PATH"
        }
    }
    if (-not $env:ANDROID_HOME -and -not $env:ANDROID_SDK_ROOT) {
        $sdkCandidates = @(
            "$env:LOCALAPPDATA\Android\Sdk",
            "C:\Android\Sdk"
        )
        foreach ($candidate in $sdkCandidates) {
            if (Test-Path $candidate) {
                $env:ANDROID_HOME = $candidate
                $env:ANDROID_SDK_ROOT = $candidate
                break
            }
        }
    }
}

function Resolve-GradleRunner {
    if (Test-Path ".\gradlew.bat") {
        return @{ Cmd = ".\gradlew.bat"; IsWrapper = $true }
    }
    $gradleCmd = Get-Command gradle -ErrorAction SilentlyContinue
    if ($gradleCmd) {
        return @{ Cmd = $gradleCmd.Source; IsWrapper = $false }
    }
    $localGradle = Get-ChildItem "$env:LOCALAPPDATA\Gradle\gradle-*\bin\gradle.bat", "C:\Gradle\gradle-*\bin\gradle.bat" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($localGradle) {
        return @{ Cmd = $localGradle.FullName; IsWrapper = $false }
    }
    throw "Neither .\gradlew.bat nor 'gradle' was found. Install Gradle 9.3.1 or run GitHub Actions via '-Action github'."
}

function Resolve-AdbExe {
    $adbCmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($adbCmd) { return $adbCmd.Source }
    $candidates = @(
        "$env:ANDROID_HOME\platform-tools\adb.exe",
        "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
        "$env:LOCALAPPDATA\Microsoft\WinGet\Packages\Google.PlatformTools_Microsoft.Winget.Source_8wekyb3d8bbwe\platform-tools\adb.exe",
        "$env:LOCALAPPDATA\Microsoft\WinGet\Links\adb.exe"
    )
    foreach ($candidate in $candidates) {
        if ($candidate -and (Test-Path $candidate)) { return $candidate }
    }
    throw "'adb' (Android Platform Tools) not found. Install Google.PlatformTools or add <ANDROID_SDK>\platform-tools to PATH."
}

function Invoke-Prep {
    Initialize-ToolchainEnv
    Write-Step "PHASE 1: Restoring Signing Keystore & Environment (.env)"

    if (-not (Test-Path "debug.keystore")) {
        if (Test-Path "debug.keystore.base64") {
            Write-Host "Decoding debug.keystore from debug.keystore.base64..."
            $b64 = (Get-Content "debug.keystore.base64" -Raw).Trim()
            [IO.File]::WriteAllBytes((Join-Path $RootDir "debug.keystore"), [Convert]::FromBase64String($b64))
            Write-Host "✓ debug.keystore restored." -ForegroundColor Green
        } elseif (Get-Command keytool -ErrorAction SilentlyContinue) {
            Write-Host "Generating debug.keystore via keytool..."
            keytool -genkeypair -v -keystore debug.keystore `
                -storepass android -alias androiddebugkey -keypass android `
                -keyalg RSA -keysize 2048 -validity 10000 `
                -dname "CN=Android Debug,O=Android,C=US"
            Write-Host "✓ debug.keystore generated." -ForegroundColor Green
        } else {
            throw "Neither debug.keystore.base64 nor 'keytool' (JDK 21) was found."
        }
    } else {
        Write-Host "✓ debug.keystore already present." -ForegroundColor Green
    }

    if (-not (Test-Path ".env")) {
        Copy-Item ".env.example" ".env"
        Write-Host "✓ Created .env from .env.example." -ForegroundColor Green
    } else {
        Write-Host "✓ .env already present." -ForegroundColor Green
    }
}

function Invoke-Tests {
    Invoke-Prep
    Write-Step "PHASE 2A: Running Unit & Robolectric Tests"
    $runner = Resolve-GradleRunner
    & $runner.Cmd :app:testDebugUnitTest --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Unit tests failed with exit code $LASTEXITCODE" }
    Write-Host "✓ All debug unit tests passed." -ForegroundColor Green
}

function Invoke-ApkBuild {
    Invoke-Prep
    Write-Step "PHASE 2B: Building Debug APK ($ApkOutput)"
    $runner = Resolve-GradleRunner
    & $runner.Cmd :app:assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "APK build failed with exit code $LASTEXITCODE" }

    if (Test-Path $ApkSource) {
        Copy-Item $ApkSource $ApkOutput -Force
        $sizeMb = [Math]::Round((Get-Item $ApkOutput).Length / 1MB, 2)
        Write-Host "✓ APK ready ($sizeMb MB) at: $(Join-Path $RootDir $ApkOutput)" -ForegroundColor Green
    } else {
        throw "Expected APK not found at $ApkSource"
    }
}

function Invoke-GitHubPush {
    Invoke-Prep
    Write-Step "PHASE 3: Pushing Project to GitHub"

    if (-not (Test-Path ".git")) {
        git init -b main
        Write-Host "✓ Initialized Git repository on branch 'main'." -ForegroundColor Green
    }

    git add .
    $status = git status --porcelain
    if ($status) {
        git commit -m "feat: HR Handbook 2026 Curved-Edge AMOLED reader with visual concepts & daily PSU intel"
        Write-Host "✓ Committed project files." -ForegroundColor Green
    } else {
        Write-Host "✓ Working tree clean (no new changes to commit)." -ForegroundColor Green
    }

    $targetRemote = if ($RepoUrl -ne "") { $RepoUrl } else { $DefaultRepoUrl }
    $hasOrigin = $false
    try {
        $originUrl = git remote get-url origin 2>$null
        if ($LASTEXITCODE -eq 0 -and $originUrl) { $hasOrigin = $true }
    } catch {}

    if ($RepoUrl -ne "" -or -not $hasOrigin) {
        if ($hasOrigin) { git remote remove origin }
        git remote add origin $targetRemote
        $originUrl = $targetRemote
    }

    Write-Host "Pushing to remote origin ($originUrl)..."
    git branch -M main
    git push -u origin main
    Write-Host "✓ Pushed to GitHub! GitHub Actions will build & publish $ApkOutput to Releases." -ForegroundColor Green
}

function Invoke-UsbInstall {
    if (-not (Test-Path $ApkOutput)) {
        Invoke-ApkBuild
    }

    Write-Step "PHASE 4: Sending & Installing $ApkOutput to Mobile via USB (ADB)"
    $adbExe = Resolve-AdbExe

    & $adbExe start-server
    & $adbExe devices -l

    $devices = & $adbExe devices | Select-String -Pattern "\tdevice$"
    if (-not $devices) {
        throw "No authorized Android phone detected over USB. Enable USB Debugging, tap 'Allow' on your phone, and re-run."
    }

    Write-Host "Installing $ApkOutput onto connected phone (preserving app data)..."
    & $adbExe install -r -t $ApkOutput

    Write-Host "Copying standalone $ApkOutput into phone's /sdcard/Download/ folder..."
    & $adbExe push $ApkOutput "/sdcard/Download/$ApkOutput"

    Write-Host "Granting notification permission & launching HR Handbook 2026..."
    & $adbExe shell pm grant $AppId android.permission.POST_NOTIFICATIONS 2>$null
    & $adbExe shell am start -n $MainActivity

    Write-Host "✓ HR Handbook 2026 is installed, copied to phone Downloads, and launched on your phone!" -ForegroundColor Green
}

switch ($Action) {
    "prep"   { Invoke-Prep }
    "test"   { Invoke-Tests }
    "apk"    { Invoke-ApkBuild }
    "github" { Invoke-GitHubPush }
    "usb"    { Invoke-UsbInstall }
    "all"    {
        Invoke-Tests
        Invoke-ApkBuild
        Invoke-GitHubPush
        Invoke-UsbInstall
    }
}
