# Copia las tablas y los datos del proyecto de Supabase (esquema "public") a la base local, y baja
# los adjuntos que estaban en Supabase Storage a la carpeta local de adjuntos.
#
# Requisitos:
#   1. Haber creado la base vacia:  database\crear-bd-local.ps1 -SinEsquema
#   2. Que el proyecto de Supabase este activo (si esta pausado, reanudarlo desde el dashboard).
#
# Uso (desde la raiz del repositorio):
#   powershell -ExecutionPolicy Bypass -File database\migrar-desde-supabase.ps1
#   powershell -ExecutionPolicy Bypass -File database\migrar-desde-supabase.ps1 -Respaldo database\respaldo.sql
#       -> restaura un respaldo ya descargado (hecho con pg_dump) sin conectarse a Supabase
#
# La clave de Supabase se toma de $env:SUPABASE_DB_PASSWORD o del archivo "CONTRA BD SUPA.txt".
# La local, del .env que dejo crear-bd-local.ps1. Ninguna se muestra en pantalla.
param(
    [string]$Respaldo = '',
    [string]$PgBin = '',
    [string]$SupabaseServidor = 'aws-0-us-west-2.pooler.supabase.com',
    [int]$SupabasePuerto = 5432,   # pooler en modo "session" (el modo "transaction", 6543, no sirve para pg_dump)
    [string]$SupabaseUsuario = 'postgres.jqpxcdcrwxduzwdhqfjh'
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'comun.ps1')

$bin = Find-PgBin $PgBin
$psql = Join-Path $bin 'psql.exe'
$env:PGCLIENTENCODING = 'UTF8'

# ---------- Base local (credenciales del .env) ----------
$config = Read-EnvFile
if (-not $config['DB_URL'] -or -not $config['DB_PASSWORD']) {
    throw "Faltan DB_URL / DB_PASSWORD en $script:EnvFile. Ejecuta primero database\crear-bd-local.ps1 -SinEsquema"
}
$local = Split-JdbcUrl $config['DB_URL']
$usuarioLocal = if ($config['DB_USER']) { $config['DB_USER'] } else { 'helpdesk' }

function Invoke-Local([string[]]$Argumentos) {
    $env:PGPASSWORD = $config['DB_PASSWORD']
    try {
        $salida = & $psql -h $local.Servidor -p $local.Puerto -U $usuarioLocal -d $local.BaseDatos -v ON_ERROR_STOP=1 @Argumentos
        if ($LASTEXITCODE -ne 0) { throw "La base local devolvio un error (ver mensaje arriba)." }
        return $salida
    } finally {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
    }
}

$tablas = [int](Invoke-Local @('-tAc', "select count(*) from information_schema.tables where table_schema = 'public'"))
if ($tablas -gt 0) {
    throw "La base local '$($local.BaseDatos)' ya tiene $tablas tabla(s). Para no mezclar datos, la migracion solo corre sobre una base vacia."
}

# ---------- 1. Respaldo de Supabase ----------
if (-not $Respaldo) {
    $clave = $env:SUPABASE_DB_PASSWORD
    $archivoClave = Join-Path $script:Raiz 'CONTRA BD SUPA.txt'
    if (-not $clave -and (Test-Path -LiteralPath $archivoClave)) { $clave = (Get-Content -LiteralPath $archivoClave -Raw).Trim() }
    if (-not $clave) { throw 'No se encontro la clave de Supabase (SUPABASE_DB_PASSWORD o "CONTRA BD SUPA.txt").' }

    $Respaldo = Join-Path $PSScriptRoot ("respaldo-supabase-" + (Get-Date -Format 'yyyyMMdd-HHmm') + ".sql")
    Write-Host "Descargando tablas y datos de Supabase en $Respaldo ..."
    $env:PGPASSWORD = $clave
    $env:PGSSLMODE = 'require'
    try {
        & (Join-Path $bin 'pg_dump.exe') -h $SupabaseServidor -p $SupabasePuerto -U $SupabaseUsuario -d postgres `
            --schema=public --no-owner --no-privileges --no-publications --no-subscriptions -f $Respaldo
        if ($LASTEXITCODE -ne 0) {
            throw 'pg_dump no pudo conectarse a Supabase. Si el proyecto esta pausado, reanudalo desde el dashboard de Supabase y vuelve a intentar.'
        }
    } finally {
        Remove-Item Env:PGPASSWORD, Env:PGSSLMODE -ErrorAction SilentlyContinue
    }
}

# ---------- 2. Restaurar en la base local (todo o nada) ----------
# Si el esquema "public" no esta en su estado por defecto (en Supabase su dueno es "postgres"),
# pg_dump incluye "CREATE SCHEMA public;", que falla porque la base nueva ya lo tiene. Se
# restaura una copia del respaldo sin esa linea.
Write-Host 'Restaurando en la base local...'
$restaurable = Join-Path ([IO.Path]::GetTempPath()) ("helpdesk-restaurar-" + [guid]::NewGuid() + ".sql")
$escritor = New-Object IO.StreamWriter($restaurable, $false, (New-Object Text.UTF8Encoding($false)))
try {
    foreach ($linea in [IO.File]::ReadLines((Resolve-Path -LiteralPath $Respaldo).Path)) {
        if ($linea -match '^\s*CREATE SCHEMA public;\s*$') { $linea = '-- omitido: ' + $linea }
        $escritor.WriteLine($linea)
    }
} finally {
    $escritor.Close()
}
try {
    Invoke-Local @('-q', '--single-transaction', '-f', $restaurable) | Out-Null
} finally {
    Remove-Item -LiteralPath $restaurable -ErrorAction SilentlyContinue
}

# RLS solo servia para cerrar la API REST de Supabase; aqui el unico cliente es el backend.
Invoke-Local @('-q', '-c', "do `$`$ declare t record; begin for t in select tablename from pg_tables where schemaname = 'public' loop execute format('alter table %I disable row level security', t.tablename); end loop; end `$`$;") | Out-Null

# Cambios de esquema posteriores a Supabase (p. ej. historial_asignaciones).
Invoke-Migraciones $psql $local.Servidor $local.Puerto $local.BaseDatos $usuarioLocal $config['DB_PASSWORD']

# ---------- 3. Adjuntos: de Supabase Storage a la carpeta local ----------
$carpeta = if ($config['STORAGE_DIR']) { $config['STORAGE_DIR'] } else { Join-Path $script:Backend 'adjuntos' }
$extensiones = @{ 'image/jpeg' = 'jpg'; 'image/png' = 'png'; 'image/webp' = 'webp'; 'image/gif' = 'gif'; 'application/pdf' = 'pdf' }
$pendientes = Invoke-Local @('-tA', '-F', '|', '-c', "select id, ticket_id, url_storage from adjuntos where url_storage like 'http%'")
$copiados = 0; $fallidos = 0
foreach ($fila in @($pendientes | Where-Object { $_ })) {
    $id, $ticketId, $url = $fila -split '\|', 3
    try {
        $temporal = [IO.Path]::GetTempFileName()
        $respuesta = Invoke-WebRequest -Uri $url -OutFile $temporal -PassThru -UseBasicParsing -TimeoutSec 60
        $tipo = ($respuesta.Headers['Content-Type'] -split ';')[0].Trim()
        if (-not $extensiones.ContainsKey($tipo)) { throw "tipo no permitido: $tipo" }
        $clave = "tickets/$ticketId/$([guid]::NewGuid()).$($extensiones[$tipo])"
        $destino = Join-Path $carpeta ($clave -replace '/', '\')
        New-Item -ItemType Directory -Force -Path (Split-Path $destino) | Out-Null
        Move-Item -LiteralPath $temporal -Destination $destino
        Invoke-Local @('-q', '-c', "update adjuntos set url_storage = '$clave' where id = $([int]$id)") | Out-Null
        $copiados++
    } catch {
        $fallidos++
        Write-Warning "No se pudo copiar el adjunto $id ($($_.Exception.Message)); queda apuntando a Supabase."
    }
}

# ---------- Resumen ----------
Write-Host ''
Write-Host 'Migracion terminada. Filas por tabla:'
Invoke-Local @('-tA', '-F', ' : ', '-c', @"
select 'usuarios', count(*) from usuarios union all
select 'tickets', count(*) from tickets union all
select 'comentarios', count(*) from comentarios union all
select 'adjuntos', count(*) from adjuntos union all
select 'categorias', count(*) from categorias
"@) | ForEach-Object { Write-Host "  $_" }
Write-Host "Adjuntos copiados a ${carpeta}: $copiados (fallidos: $fallidos)"
Write-Host "Respaldo de Supabase guardado en: $Respaldo (contiene datos personales: no lo subas a GitHub)"
