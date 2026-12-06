param([switch]$SkipFrontendBuild)

$ErrorActionPreference = "Stop"
$projectDirectory = Split-Path -Parent $PSScriptRoot

Push-Location $projectDirectory
try {
    if (-not $SkipFrontendBuild) {
        if (-not (Test-Path -LiteralPath (Join-Path $projectDirectory 'frontend/node_modules'))) {
            & npm --prefix frontend ci
            if ($LASTEXITCODE -ne 0) { throw "Frontend dependency installation failed." }
        }
        & npm --prefix frontend run build
        if ($LASTEXITCODE -ne 0) { throw "Frontend build failed." }
    }
    & mvn -f backend/pom.xml spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw "LearnF exited with code $LASTEXITCODE." }
}
finally { Pop-Location }
