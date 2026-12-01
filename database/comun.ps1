# Funciones compartidas por los scripts de base de datos.
# Se cargan con:  . (Join-Path $PSScriptRoot 'comun.ps1')

$script:Raiz = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$script:Backend = Join-Path $script:Raiz 'backend\helpdesk-ai-backend'
$script:EnvFile = Join-Path $script:Backend '.env'
# Migraciones de Flyway (V1 = esquema inicial). El backend las aplica solo al arrancar.
$script:Migraciones = Join-Path $script:Backend 'src\main\resources\db\migration'

# Carpeta "bin" de PostgreSQL: la indicada, la de psql en el PATH o la version instalada mas nueva.
function Find-PgBin([string]$PgBin) {
    if ($PgBin) { return $PgBin }
    $enPath = Get-Command psql.exe -ErrorAction SilentlyContinue
    if ($enPath) { return (Split-Path $enPath.Source) }
    $instalado = Get-ChildItem 'C:\Program Files\PostgreSQL\*\bin\psql.exe' -ErrorAction SilentlyContinue |
        Sort-Object { [int]($_.Directory.Parent.Name -replace '\D', '') } -Descending |
        Select-Object -First 1
    if ($instalado) { return $instalado.DirectoryName }
    throw 'No se encontro psql.exe. Instala PostgreSQL o indica su carpeta bin con -PgBin "C:\...\bin".'
}

# Lee backend/helpdesk-ai-backend/.env como tabla NOMBRE -> valor.
function Read-EnvFile {
    $valores = @{}
    if (Test-Path -LiteralPath $script:EnvFile) {
        foreach ($linea in [IO.File]::ReadAllLines($script:EnvFile)) {
            if ($linea -match '^\s*([A-Z_]+)\s*=\s*(.*?)\s*$') { $valores[$Matches[1]] = $Matches[2] }
        }
    }
    return $valores
}

# Agrega o reemplaza NOMBRE=valor en el .env sin tocar las demas lineas.
function Set-EnvValue([string]$Nombre, [string]$Valor) {
    $lineas = New-Object System.Collections.Generic.List[string]
    if (Test-Path -LiteralPath $script:EnvFile) { $lineas.AddRange([IO.File]::ReadAllLines($script:EnvFile)) }
    $reemplazada = $false
    for ($i = 0; $i -lt $lineas.Count; $i++) {
        if ($lineas[$i] -match "^\s*$Nombre\s*=") { $lineas[$i] = "$Nombre=$Valor"; $reemplazada = $true }
    }
    if (-not $reemplazada) { $lineas.Add("$Nombre=$Valor") }
    [IO.File]::WriteAllLines($script:EnvFile, $lineas)
}

function New-RandomBytes([int]$Cantidad) {
    $bytes = New-Object byte[] $Cantidad
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    return , $bytes
}

# Clave aleatoria solo con caracteres hexadecimales (segura para escribirla dentro de SQL).
function New-HexPassword { return (-join ((New-RandomBytes 20) | ForEach-Object { $_.ToString('x2') })) }

# Clave JWT HS256: 32 bytes aleatorios en Base64.
function New-JwtSecret { return [Convert]::ToBase64String((New-RandomBytes 32)) }

# Aplica en orden las migraciones posteriores a la V1 (todas se pueden ejecutar varias veces).
# Es opcional: Flyway hace lo mismo al arrancar el backend.
function Invoke-Migraciones([string]$Psql, [string]$Servidor, [int]$Puerto, [string]$BaseDatos, [string]$Usuario, [string]$Clave) {
    $env:PGPASSWORD = $Clave
    $env:PGCLIENTENCODING = 'UTF8'
    try {
        foreach ($archivo in (Get-ChildItem $script:Migraciones -Filter 'V*.sql' | Where-Object { $_.Name -notlike 'V1__*' } | Sort-Object { [int]($_.Name -replace '^V(\d+)__.*', '$1') })) {
            & $Psql -h $Servidor -p $Puerto -U $Usuario -d $BaseDatos -v ON_ERROR_STOP=1 -q -f $archivo.FullName
            if ($LASTEXITCODE -ne 0) { throw "Fallo la migracion $($archivo.Name) (ver mensaje arriba)." }
            Write-Host "Migracion aplicada: $($archivo.Name)"
        }
    } finally {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
    }
}

# Separa "jdbc:postgresql://servidor:puerto/base?..." en sus partes.
function Split-JdbcUrl([string]$Url) {
    if ($Url -notmatch '^jdbc:postgresql://([^:/]+)(?::(\d+))?/([^?]+)') { throw "DB_URL no tiene el formato jdbc:postgresql://servidor:puerto/base" }
    $puerto = 5432
    if ($Matches[2]) { $puerto = [int]$Matches[2] }
    return @{ Servidor = $Matches[1]; Puerto = $puerto; BaseDatos = $Matches[3] }
}
