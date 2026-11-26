$ErrorActionPreference = "Stop"

$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$MvnCmd = "C:\Program Files\JetBrains\IntelliJ IDEA 2025.3.1.1\plugins\maven\lib\maven3\bin\mvn.cmd"
$JPackage = "C:\Program Files\Java\jdk-21.0.12\bin\jpackage.exe"

if (-not (Test-Path $MvnCmd)) {
    $MvnOnPath = Get-Command mvn -ErrorAction SilentlyContinue
    if ($MvnOnPath) { $MvnCmd = $MvnOnPath.Source } else { throw "Maven not found" }
}
if (-not (Test-Path $JPackage)) {
    $JpOnPath = Get-Command jpackage -ErrorAction SilentlyContinue
    if ($JpOnPath) { $JPackage = $JpOnPath.Source } else { throw "jpackage not found" }
}

Push-Location $ProjectDir
try {
    & $MvnCmd clean package
    if ($LASTEXITCODE -ne 0) { throw "Maven package failed" }

    $InputDir = Join-Path $ProjectDir "target\jpackage-input"
    $DistDir = Join-Path $ProjectDir "dist"
    if (Test-Path $InputDir) { Remove-Item -Recurse -Force $InputDir }
    if (Test-Path $DistDir) { Remove-Item -Recurse -Force $DistDir }

    New-Item -ItemType Directory -Force -Path $InputDir | Out-Null
    Copy-Item "target\create-fly-recipe-studio-1.0.0.jar" -Destination $InputDir
    Copy-Item "target\libs\*.jar" -Destination $InputDir

    & $JPackage `
        --type app-image `
        --name "CreateFlyRecipeStudio" `
        --app-version "1.0.0" `
        --vendor "Create-Fly Studio" `
        --input $InputDir `
        --main-jar "create-fly-recipe-studio-1.0.0.jar" `
        --main-class "com.createfly.studio.Launcher" `
        --icon "src\main\resources\icons\icon.ico" `
        --dest $DistDir

    if ($LASTEXITCODE -ne 0) { throw "jpackage failed" }
    Write-Host "Standalone Windows app-image created at: $DistDir\CreateFlyRecipeStudio\CreateFlyRecipeStudio.exe" -ForegroundColor Green
}
finally {
    Pop-Location
}
