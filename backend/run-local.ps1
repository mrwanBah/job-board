$ErrorActionPreference = "Stop"
if (-not $env:JWT_SECRET) {
    $keyBytes = New-Object byte[] 48
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($keyBytes) } finally { $random.Dispose() }
    $env:JWT_SECRET = [Convert]::ToBase64String($keyBytes)
}
Push-Location $PSScriptRoot
try { & .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE } }
finally { Pop-Location }
