# Levanta el backend conectado a Supabase cargando las claves desde .env
# (backend/helpdesk-ai-backend/.env, que NO se sube a GitHub).
#
# Uso (desde cualquier carpeta):
#   powershell -ExecutionPolicy Bypass -File backend\helpdesk-ai-backend\levantar-backend.ps1

$backend = $PSScriptRoot
$raiz = Resolve-Path (Join-Path $backend '..\..')

# 1. Variables del archivo .env (formato NOMBRE=valor, se ignoran líneas vacías o con #)
$envFile = Join-Path $backend '.env'
if (Test-Path $envFile) {
    Get-Content $envFile | Where-Object { $_ -match '^\s*([A-Z_]+)\s*=\s*(.+?)\s*$' } | ForEach-Object {
        Set-Item -Path ('env:' + $Matches[1]) -Value $Matches[2]
    }
    # Google muestra la contraseña de aplicación como "abcd efgh ijkl mnop": se usa sin espacios.
    if ($env:MAIL_PASSWORD) { $env:MAIL_PASSWORD = $env:MAIL_PASSWORD -replace '\s', '' }
} else {
    Write-Warning "No existe ${envFile} - la IA, los adjuntos y los correos quedaran deshabilitados."
}

# 2. Clave de la base de datos: del .env o, si falta, del archivo local "CONTRA BD SUPA.txt"
$archivoClave = Join-Path $raiz 'CONTRA BD SUPA.txt'
if (-not $env:DB_PASSWORD -and (Test-Path -LiteralPath $archivoClave)) {
    $env:DB_PASSWORD = (Get-Content -LiteralPath $archivoClave -Raw).Trim()
}
if (-not $env:DB_PASSWORD) {
    Write-Error 'Falta DB_PASSWORD (agregala al .env).'
    exit 1
}

foreach ($n in 'GEMINI_API_KEY', 'SUPABASE_URL', 'SUPABASE_SERVICE_KEY', 'MAIL_USERNAME', 'MAIL_PASSWORD') {
    $estado = if ([Environment]::GetEnvironmentVariable($n)) { 'configurada' } else { 'FALTA' }
    Write-Host ("  {0,-22} {1}" -f $n, $estado)
}

& (Join-Path $backend 'mvnw.cmd') -q -f (Join-Path $backend 'pom.xml') spring-boot:run
