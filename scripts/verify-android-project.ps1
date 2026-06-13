param(
    [switch] $SkipGradle
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

function Assert-Exists($path) {
    if (-not (Test-Path -LiteralPath $path)) {
        throw "Missing required path: $path"
    }
}

function Assert-Xml($path) {
    [xml](Get-Content -Encoding UTF8 -LiteralPath $path) | Out-Null
    Write-Host "xml ok: $path"
}

Push-Location $root
try {
    Assert-Exists "settings.gradle"
    Assert-Exists "build.gradle"
    Assert-Exists "app\build.gradle"
    Assert-Exists "app\src\main\AndroidManifest.xml"
    Assert-Exists "app\src\main\java\com\vocaflow\android\MainActivity.java"
    Assert-Exists "app\src\main\java\com\vocaflow\android\Word.java"
    Assert-Exists "app\src\main\java\com\vocaflow\android\WordBook.java"
    Assert-Exists "app\src\main\java\com\vocaflow\android\StudyState.java"
    Assert-Exists "app\src\main\java\com\vocaflow\android\StudySlice.java"
    Assert-Exists "app\src\main\java\com\vocaflow\android\CsvWordParser.java"
    Assert-Exists "app\src\main\java\com\vocaflow\android\ReviewQueue.java"
    Assert-Exists "app\src\test\java\com\vocaflow\android\CsvWordParserTest.java"
    Assert-Exists "app\src\test\java\com\vocaflow\android\ReviewQueueTest.java"
    Assert-Exists "app\src\test\java\com\vocaflow\android\WordTest.java"

    Assert-Xml "app\src\main\AndroidManifest.xml"
    Assert-Xml "app\src\main\res\values\strings.xml"
    Assert-Xml "app\src\main\res\values\styles.xml"
    Assert-Xml "app\src\main\res\values\colors.xml"
    Assert-Xml "app\src\main\res\drawable\ic_launcher.xml"

    $java = Get-Command java -ErrorAction SilentlyContinue
    $gradle = Get-Command gradle -ErrorAction SilentlyContinue

    if ($SkipGradle) {
        Write-Host "Skipping Gradle checks because -SkipGradle was provided."
        exit 0
    }

    if (-not $java) {
        Write-Host "Java was not found on PATH; install JDK 17 before running Gradle checks."
        exit 2
    }

    if (-not $gradle) {
        Write-Host "Gradle was not found on PATH; use Android Studio Gradle Sync or install Gradle before CLI checks."
        exit 2
    }

    gradle testDebugUnitTest
    gradle assembleDebug
} finally {
    Pop-Location
}
