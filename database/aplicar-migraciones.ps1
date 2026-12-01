# Aplica a una base que YA existe las migraciones del backend (src/main/resources/db/migration, V2 en adelante).
# Normalmente no hace falta: Flyway las aplica solo al arrancar el backend.
# No borra datos y se puede ejecutar las veces que haga falta. Usa las credenciales del .env.
#
# Uso (desde la raiz del repositorio):
#   powershell -ExecutionPolicy Bypass -File database\aplicar-migraciones.ps1
param([string]$PgBin = '')
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'comun.ps1')

$config = Read-EnvFile
if (-not $config['DB_URL'] -or -not $config['DB_PASSWORD']) {
    throw "Faltan DB_URL / DB_PASSWORD en $script:EnvFile. Ejecuta primero database\crear-bd-local.ps1"
}
$bd = Split-JdbcUrl $config['DB_URL']
$usuario = if ($config['DB_USER']) { $config['DB_USER'] } else { 'helpdesk' }

Invoke-Migraciones (Join-Path (Find-PgBin $PgBin) 'psql.exe') $bd.Servidor $bd.Puerto $bd.BaseDatos $usuario $config['DB_PASSWORD']
Write-Host 'Esquema al dia.'
