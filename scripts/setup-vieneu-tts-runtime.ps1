param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot ".."))
)

$ErrorActionPreference = "Stop"
$AudioCppCommit = "0097d365a00b52a6991ad7618f0a04e8d2935e47"
$AudioCppArchiveSha256 = "567F3688CB2FCA752BE2DE010E12D7B66DDD2FBF45450F681CA3F7BEE21EB64C"
$SeaG2pCommit = "dae5ca83ea45f356c43bdb70a1bcd42e8729ff16"
$SeaG2pArchiveSha256 = "CF725FB3ECC86C7D4F28D91BC8093E45A61B9D7019FF457E27739C18A1FE2630"
$CargoNdkVersion = "4.1.2"
$CargoNdkArchiveSha256 = "e2687c647748a8fb1c06981a4fc39376a5b5f640474db3f73de7ae247b7c55e0"
$ThirdPartyRoot = Join-Path $ProjectRoot "modules/vieneu-tts/src/main/cpp/third_party"
$AudioCppDestination = Join-Path $ThirdPartyRoot "audio.cpp"
$AudioCppRequired = @("CMakeLists.txt", "include/audiocpp.h", "model_specs/vieneu_v3_turbo.json")
$WorkspaceTemp = Join-Path $ProjectRoot ".codex-tmp"
$Work = Join-Path $WorkspaceTemp "vieneu-runtime-$([guid]::NewGuid().ToString('N').Substring(0, 8))"
$ExtractRoot = Join-Path $Work "extract"
$CargoRoot = Join-Path $Work "cargo"

function Assert-PathWithin([string]$Child, [string]$Parent) {
    $resolvedParent = [IO.Path]::GetFullPath($Parent).TrimEnd([IO.Path]::DirectorySeparatorChar)
    $resolvedChild = [IO.Path]::GetFullPath($Child)
    if (-not $resolvedChild.StartsWith(
        "$resolvedParent$([IO.Path]::DirectorySeparatorChar)",
        [StringComparison]::OrdinalIgnoreCase
    )) {
        throw "Refusing filesystem operation outside the expected directory: $resolvedChild"
    }
    return $resolvedChild
}

function Install-PinnedArchive(
    [string]$Url,
    [string]$Sha256,
    [string]$Destination,
    [string[]]$RequiredFiles,
    [string]$ArchivePrefix
) {
    if (($RequiredFiles | Where-Object { -not (Test-Path (Join-Path $Destination $_)) }).Count -eq 0) {
        return
    }
    if (Test-Path -LiteralPath $Destination) {
        $safeDestination = Assert-PathWithin $Destination $ProjectRoot
        Remove-Item -LiteralPath $safeDestination -Recurse -Force
    }

    $archive = Join-Path $Work "$ArchivePrefix.zip"
    Invoke-WebRequest -Uri $Url -OutFile $archive
    $actualHash = (Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash
    if ($actualHash -ne $Sha256) {
        throw "$ArchivePrefix source archive checksum mismatch: $actualHash"
    }

    $extract = Join-Path $ExtractRoot $ArchivePrefix
    New-Item -ItemType Directory -Path $extract -Force | Out-Null
    Expand-Archive -LiteralPath $archive -DestinationPath $extract

    $candidate = Get-ChildItem -LiteralPath $extract -Directory |
        Where-Object { $_.Name -like "$ArchivePrefix-*" } |
        Select-Object -First 1
    if ($null -eq $candidate -or ($RequiredFiles | Where-Object {
        -not (Test-Path (Join-Path $candidate.FullName $_))
    }).Count -ne 0) {
        throw "$ArchivePrefix source archive did not contain the expected files"
    }

    New-Item -ItemType Directory -Path (Split-Path $Destination) -Force | Out-Null
    Move-Item -LiteralPath $candidate.FullName -Destination $Destination
}

New-Item -ItemType Directory -Path $Work,$ExtractRoot,$ThirdPartyRoot -Force | Out-Null
try {
    Install-PinnedArchive `
        "https://codeload.github.com/0xShug0/audio.cpp/zip/$AudioCppCommit" `
        $AudioCppArchiveSha256 `
        $AudioCppDestination `
        $AudioCppRequired `
        "audio.cpp"

    $cargoCommand = Get-Command cargo -ErrorAction SilentlyContinue
    if ($null -eq $cargoCommand) {
        throw "VieNeu-TTS needs Rust Cargo to build the SEA-G2P Android library. Install Rust, then rerun this script."
    }

    $seaG2pRoot = Join-Path $Work "sea-g2p"
    Install-PinnedArchive `
        "https://codeload.github.com/pnnbao97/sea-g2p/zip/$SeaG2pCommit" `
        $SeaG2pArchiveSha256 `
        $seaG2pRoot `
        @("Cargo.toml", "src/capi.rs", "src/lib.rs") `
        "sea-g2p"

    $androidNdk = $env:ANDROID_NDK_HOME
    if ([string]::IsNullOrWhiteSpace($androidNdk)) { $androidNdk = $env:ANDROID_NDK_ROOT }
    if ([string]::IsNullOrWhiteSpace($androidNdk)) {
        $sdk = $env:ANDROID_SDK_ROOT
        if ([string]::IsNullOrWhiteSpace($sdk)) { $sdk = $env:ANDROID_HOME }
        if ([string]::IsNullOrWhiteSpace($sdk)) {
            $localProperties = Join-Path $ProjectRoot "local.properties"
            if (Test-Path -LiteralPath $localProperties) {
                $sdkLine = Get-Content -LiteralPath $localProperties |
                    Where-Object { $_ -match '^sdk\.dir=' } |
                    Select-Object -First 1
                if ($sdkLine) { $sdk = ($sdkLine -replace '^sdk\.dir=', '').Replace('\\:', ':').Replace('\\\\', '\') }
            }
        }
        if (-not [string]::IsNullOrWhiteSpace($sdk)) {
            $androidNdk = Join-Path $sdk "ndk/27.0.12077973"
        }
    }
    if ([string]::IsNullOrWhiteSpace($androidNdk) -or
        -not (Test-Path (Join-Path $androidNdk "build/cmake/android.toolchain.cmake"))) {
        throw "Android NDK 27.0.12077973 was not found. Set ANDROID_NDK_HOME to its directory."
    }

    $rustupCommand = Get-Command rustup -ErrorAction SilentlyContinue
    if ($null -ne $rustupCommand) {
        & $rustupCommand.Source target add aarch64-linux-android x86_64-linux-android
        if ($LASTEXITCODE -ne 0) { throw "Could not install Rust Android targets" }
    }

    $cargoNdk = Join-Path $CargoRoot "bin/cargo-ndk.exe"
    if (-not (Test-Path -LiteralPath $cargoNdk)) {
        $cargoNdkArchive = Join-Path $Work "cargo-ndk.zip"
        Invoke-WebRequest `
            -Uri "https://github.com/bbqsrc/cargo-ndk/releases/download/v$CargoNdkVersion/cargo-ndk-x86_64-pc-windows-msvc-v$CargoNdkVersion.zip" `
            -OutFile $cargoNdkArchive
        $cargoNdkHash = (Get-FileHash -LiteralPath $cargoNdkArchive -Algorithm SHA256).Hash
        if ($cargoNdkHash -ne $CargoNdkArchiveSha256) {
            throw "cargo-ndk release checksum mismatch: $cargoNdkHash"
        }
        $cargoNdkExtract = Join-Path $Work "cargo-ndk-extract"
        Expand-Archive -LiteralPath $cargoNdkArchive -DestinationPath $cargoNdkExtract
        $cargoNdkExecutable = Get-ChildItem -LiteralPath $cargoNdkExtract -Filter "cargo-ndk.exe" -Recurse |
            Select-Object -First 1
        if ($null -eq $cargoNdkExecutable) { throw "cargo-ndk release did not contain cargo-ndk.exe" }
        New-Item -ItemType Directory -Path (Split-Path $cargoNdk) -Force | Out-Null
        Copy-Item -LiteralPath $cargoNdkExecutable.FullName -Destination $cargoNdk
    }

    $jniLibs = Join-Path $ProjectRoot "modules/vieneu-tts/src/main/jniLibs"
    New-Item -ItemType Directory -Path $jniLibs -Force | Out-Null
    $env:ANDROID_NDK_HOME = $androidNdk
    $env:ANDROID_NDK_ROOT = $androidNdk
    $env:PATH = "$(Split-Path $cargoNdk);$env:PATH"
    Push-Location $seaG2pRoot
    try {
        & $cargoCommand.Source ndk --platform 26 --target arm64-v8a --target x86_64 `
            -o $jniLibs build --release --no-default-features --features capi
        if ($LASTEXITCODE -ne 0) { throw "Could not build SEA-G2P for Android" }
    } finally {
        Pop-Location
    }

    foreach ($abi in @("arm64-v8a", "x86_64")) {
        $library = Join-Path $jniLibs "$abi/libsea_g2p_rs.so"
        if (-not (Test-Path -LiteralPath $library)) {
            throw "SEA-G2P Android library was not generated for $abi"
        }
    }
    Write-Host "VieNeu audio.cpp and SEA-G2P Android runtimes are ready."
} finally {
    $resolvedTemp = [IO.Path]::GetFullPath($WorkspaceTemp).TrimEnd([IO.Path]::DirectorySeparatorChar)
    $resolvedWork = [IO.Path]::GetFullPath($Work)
    if ($resolvedWork.StartsWith("$resolvedTemp$([IO.Path]::DirectorySeparatorChar)") -and
        (Test-Path -LiteralPath $resolvedWork)) {
        Remove-Item -LiteralPath $resolvedWork -Recurse -Force
    }
}
