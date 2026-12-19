param(
    [switch]$SkipHostTests,
    [switch]$CheckOnly
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$RustRoot = Join-Path $ProjectRoot "native\drduc-rust"
$JniLibsDest = Join-Path $ProjectRoot "modules\native-core\src\main\jniLibs"

if (-not $env:CARGO_HOME -and (Test-Path "D:\Dev\Tools\Rust\cargo")) {
    $env:CARGO_HOME = "D:\Dev\Tools\Rust\cargo"
}
if (-not $env:RUSTUP_HOME -and (Test-Path "D:\Dev\Tools\Rust\rustup")) {
    $env:RUSTUP_HOME = "D:\Dev\Tools\Rust\rustup"
}
if ($env:CARGO_HOME -and (Test-Path (Join-Path $env:CARGO_HOME "bin"))) {
    $env:Path = (Join-Path $env:CARGO_HOME "bin") + ";" + $env:Path
}

if (-not (Get-Command cargo -ErrorAction SilentlyContinue)) {
    throw "cargo not found on PATH. Install Rustup (https://rustup.rs) or set CARGO_HOME."
}

$NdkDir = if ($env:ANDROID_NDK_HOME) {
    $env:ANDROID_NDK_HOME
} elseif ($env:ANDROID_NDK_ROOT) {
    $env:ANDROID_NDK_ROOT
} elseif ($env:ANDROID_HOME -and (Test-Path (Join-Path $env:ANDROID_HOME "ndk\27.0.12077973"))) {
    Join-Path $env:ANDROID_HOME "ndk\27.0.12077973"
} else {
    $null
}

if (-not $NdkDir -or -not (Test-Path $NdkDir)) {
    throw "Android NDK 27.0.12077973 not found. Set ANDROID_NDK_HOME or ANDROID_HOME."
}

$env:ANDROID_NDK_HOME = $NdkDir
$env:ANDROID_NDK_ROOT = $NdkDir

$installedTargets = (& rustup target list --installed) 2>$null
$requiredTargets = @("aarch64-linux-android", "x86_64-linux-android")
$missingTargets = @($requiredTargets | Where-Object { $installedTargets -notcontains $_ })
if ($missingTargets.Count -gt 0) {
    Write-Host "Installing missing Rust Android targets: $($missingTargets -join ', ')"
    & rustup target add @missingTargets
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to install Rust Android targets ($($missingTargets -join ', '))."
    }
}

if (-not $SkipHostTests) {
    Write-Host "Running host workspace unit tests..."
    & cargo test --manifest-path (Join-Path $RustRoot "Cargo.toml") --workspace
    if ($LASTEXITCODE -ne 0) {
        throw "cargo test --workspace failed."
    }
}

if ($CheckOnly) {
    Write-Host "CheckOnly complete."
    exit 0
}

$hasCargoNdk = $false
try {
    & cargo ndk --version *> $null
    if ($LASTEXITCODE -eq 0) { $hasCargoNdk = $true }
} catch {
    $hasCargoNdk = $false
}
if (-not $hasCargoNdk) {
    Write-Host "Installing cargo-ndk 4.1.2..."
    & cargo install cargo-ndk --version 4.1.2 --locked
    if ($LASTEXITCODE -ne 0) {
        throw "Failed to install cargo-ndk."
    }
}

New-Item -ItemType Directory -Force -Path $JniLibsDest | Out-Null

Push-Location $RustRoot
try {
    & cargo ndk --platform 26 -t arm64-v8a -t x86_64 -o $JniLibsDest build --release -p drduc_native
    if ($LASTEXITCODE -ne 0) {
        throw "cargo ndk build failed."
    }
} finally {
    Pop-Location
}

$verifyScript = Join-Path $ProjectRoot "scripts\verify-apk-16kb-alignment.py"
foreach ($abi in @("arm64-v8a", "x86_64")) {
    $so = Join-Path $JniLibsDest "$abi\libdrduc_native.so"
    if (-not (Test-Path $so)) {
        throw "Missing generated native library: $so"
    }
    $lenKb = [math]::Round((Get-Item $so).Length / 1KB, 1)
    Write-Host "Built $abi/libdrduc_native.so ($lenKb KB)"
}
# Strict check: EVERY PT_LOAD segment of EVERY 64-bit .so must have p_align >= 0x4000
python $verifyScript $JniLibsDest
if ($LASTEXITCODE -ne 0) {
    throw "16 KB ELF LOAD alignment check failed for $JniLibsDest!"
}
