# Levanta el backend conectado al PostgreSQL local cargando las claves desde .env
# (backend/helpdesk-ai-backend/.env, que NO se sube a GitHub).
#
# Primera vez: crear la base con  database\crear-bd-local.ps1  (deja DB_URL, DB_USER,
# DB_PASSWORD y JWT_SECRET en el .env).
#
# Uso (desde cualquier carpeta):
#   powershell -ExecutionPolicy Bypass -File backend\helpdesk-ai-backend\levantar-backend.ps1

$backend = $PSScriptRoot

# 1. Variables del archivo .env (formato NOMBRE=valor, se ignoran lineas vacias o con #)
$envFile = Join-Path $backend '.env'
if (Test-Path $envFile) {
    Get-Content $envFile | Where-Object { $_ -match '^\s*([A-Z_]+)\s*=\s*(.+?)\s*$' } | ForEach-Object {
        Set-Item -Path ('env:' + $Matches[1]) -Value $Matches[2]
    }
    # Google muestra la contrasena de aplicacion como "abcd efgh ijkl mnop": se usa sin espacios.
    if ($env:MAIL_PASSWORD) { $env:MAIL_PASSWORD = $env:MAIL_PASSWORD -replace '\s', '' }
} else {
    Write-Warning "No existe ${envFile}. Crea la base con: powershell -ExecutionPolicy Bypass -File database\crear-bd-local.ps1"
}

# 2. Base de datos
if (-not $env:DB_PASSWORD) {
    Write-Error 'Falta DB_PASSWORD en el .env. Ejecuta primero database\crear-bd-local.ps1'
    exit 1
}

# 3. Clave JWT: sin ella el backend no arranca. Si el .env no la trae se usa una temporal
#    (las sesiones se cierran cada vez que se reinicia el backend).
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 32
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $env:JWT_SECRET = [Convert]::ToBase64String($bytes)
    Write-Warning 'JWT_SECRET no esta en el .env: se usa una clave temporal (agregala al .env para que las sesiones sobrevivan a un reinicio).'
}

# 4. Adjuntos: carpeta "adjuntos" junto al backend, salvo que el .env indique otra.
if (-not $env:STORAGE_DIR) { $env:STORAGE_DIR = Join-Path $backend 'adjuntos' }

Write-Host ("  {0,-22} {1}" -f 'DB_URL', $(if ($env:DB_URL) { $env:DB_URL } else { 'jdbc:postgresql://localhost:5432/helpdesk (por defecto)' }))
Write-Host ("  {0,-22} {1}" -f 'STORAGE_DIR', $env:STORAGE_DIR)
foreach ($n in 'GEMINI_API_KEY', 'MAIL_USERNAME', 'MAIL_PASSWORD') {
    $estado = if ([Environment]::GetEnvironmentVariable($n)) { 'configurada' } else { 'FALTA' }
    Write-Host ("  {0,-22} {1}" -f $n, $estado)
}

& (Join-Path $backend 'mvnw.cmd') -q -f (Join-Path $backend 'pom.xml') spring-boot:run
