# Crea la base "helpdesk" y su usuario "helpdesk" en el PostgreSQL instalado en esta PC, y guarda
# las credenciales en backend/helpdesk-ai-backend/.env (archivo que NO se sube a GitHub).
#
# Uso (desde la raiz del repositorio):
#   powershell -ExecutionPolicy Bypass -File database\crear-bd-local.ps1
#       -> base nueva con el esquema (migraciones de Flyway del backend) y los usuarios de prueba (admin y tecnico)
#   powershell -ExecutionPolicy Bypass -File database\crear-bd-local.ps1 -SinEsquema
#       -> solo la base vacia, para luego copiar datos con database\migrar-desde-supabase.ps1
#
# Pide UNA vez la clave del superusuario "postgres" (la que elegiste al instalar PostgreSQL);
# solo se usa dentro de este proceso. El script no borra nada: si la base ya tiene tablas, no la toca.
param(
    [switch]$SinEsquema,
    [Security.SecureString]$ClavePostgres = $null,   # la pasa restablecer-clave-postgres.ps1; si falta, se pregunta
    [string]$PgBin = '',
    [string]$Servidor = 'localhost',
    [int]$Puerto = 5432,
    [string]$BaseDatos = 'helpdesk',
    [string]$Usuario = 'helpdesk'
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'comun.ps1')

$psql = Join-Path (Find-PgBin $PgBin) 'psql.exe'
$env:PGCLIENTENCODING = 'UTF8'

function Invoke-Sql([string]$ComoUsuario, [string]$Base, [string]$Sql) {
    $resultado = & $psql -h $Servidor -p $Puerto -U $ComoUsuario -d $Base -v ON_ERROR_STOP=1 -tAc $Sql
    if ($LASTEXITCODE -ne 0) { throw "PostgreSQL devolvio un error (ver mensaje arriba)." }
    return $resultado
}

function Invoke-SqlFile([string]$Archivo) {
    & $psql -h $Servidor -p $Puerto -U $Usuario -d $BaseDatos -v ON_ERROR_STOP=1 -q -f $Archivo
    if ($LASTEXITCODE -ne 0) { throw "Fallo al ejecutar $Archivo (ver mensaje arriba)." }
}

$claveApp = New-HexPassword

# ---------- 1. Usuario y base (como superusuario "postgres") ----------
$segura = $ClavePostgres
if (-not $segura) { $segura = Read-Host "Clave del usuario 'postgres' de tu PostgreSQL (si no la recuerdas: database\restablecer-clave-postgres.ps1)" -AsSecureString }
$env:PGPASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
    [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura))
try {
    if ((Invoke-Sql 'postgres' 'postgres' "select 1 from pg_roles where rolname = '$Usuario'") -eq '1') {
        Invoke-Sql 'postgres' 'postgres' "alter role $Usuario with login password '$claveApp'" | Out-Null
        Write-Host "Usuario '$Usuario' ya existia: se le asigno una clave nueva."
    } else {
        Invoke-Sql 'postgres' 'postgres' "create role $Usuario with login password '$claveApp'" | Out-Null
        Write-Host "Usuario '$Usuario' creado."
    }

    if ((Invoke-Sql 'postgres' 'postgres' "select 1 from pg_database where datname = '$BaseDatos'") -eq '1') {
        Write-Host "La base '$BaseDatos' ya existia (no se borra nada)."
    } else {
        Invoke-Sql 'postgres' 'postgres' "create database $BaseDatos owner $Usuario encoding 'UTF8' template template0" | Out-Null
        Write-Host "Base '$BaseDatos' creada."
    }
} finally {
    Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}

# ---------- 2. Credenciales en el .env ----------
Set-EnvValue 'DB_URL' "jdbc:postgresql://${Servidor}:${Puerto}/${BaseDatos}"
Set-EnvValue 'DB_USER' $Usuario
Set-EnvValue 'DB_PASSWORD' $claveApp
if (-not (Read-EnvFile)['JWT_SECRET']) {
    Set-EnvValue 'JWT_SECRET' (New-JwtSecret)
    Write-Host 'JWT_SECRET generado.'
}
Write-Host "Credenciales guardadas en $script:EnvFile"

# ---------- 3. Esquema y usuarios de prueba (como "helpdesk", que queda como dueno de las tablas) ----------
$env:PGPASSWORD = $claveApp
try {
    $tablas = [int](Invoke-Sql $Usuario $BaseDatos "select count(*) from information_schema.tables where table_schema = 'public'")
    if ($tablas -gt 0) {
        Write-Host "La base ya tiene $tablas tabla(s): no se carga el esquema."
    } elseif ($SinEsquema) {
        Write-Host 'Base vacia lista. Siguiente paso: database\migrar-desde-supabase.ps1'
    } else {
        Invoke-SqlFile (Join-Path $script:Migraciones 'V1__esquema_inicial.sql')
        Invoke-SqlFile (Join-Path $PSScriptRoot 'usuarios-prueba.sql')
        Invoke-Migraciones $psql $Servidor $Puerto $BaseDatos $Usuario $claveApp
        Write-Host 'Esquema cargado. Usuarios de prueba: admin@helpdeskai.com / Admin123!  y  tecnico@helpdeskai.com / Tecnico123!'
    }
} finally {
    Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
}
