# Restablece la clave del superusuario "postgres" (cuando no la recuerdas) y luego crea la base
# "helpdesk" con crear-bd-local.ps1.
#
# Ejecutar en una PowerShell abierta COMO ADMINISTRADOR, desde la raiz del repositorio:
#   powershell -ExecutionPolicy Bypass -File database\restablecer-clave-postgres.ps1
#
# Que hace (y deshace):
#   1. Guarda una copia de pg_hba.conf y agrega al inicio dos reglas TEMPORALES que dejan entrar
#      sin clave SOLO al usuario "postgres" y SOLO desde esta misma PC (127.0.0.1 y ::1).
#   2. Reinicia el servicio de PostgreSQL y cambia la clave de "postgres" por la que escribas.
#   3. Restaura el pg_hba.conf original y reinicia el servicio otra vez, aunque algo falle.
param(
    [string]$Servicio = '',
    [switch]$SinCrearBase
)
$ErrorActionPreference = 'Stop'

$identidad = [Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()
if (-not $identidad.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    # Se vuelve a abrir en una ventana de administrador (Windows pide confirmar). -NoExit deja la
    # ventana abierta al terminar para que se pueda leer el resultado.
    Write-Host 'Se necesitan permisos de administrador: acepta la ventana de confirmacion de Windows.'
    $argumentos = @('-NoExit', '-ExecutionPolicy', 'Bypass', '-File', "`"$PSCommandPath`"")
    if ($Servicio) { $argumentos += @('-Servicio', $Servicio) }
    if ($SinCrearBase) { $argumentos += '-SinCrearBase' }
    try {
        Start-Process powershell.exe -Verb RunAs -ArgumentList $argumentos
    } catch {
        throw 'No se obtuvieron permisos de administrador (se cancelo la confirmacion de Windows). No se cambio nada.'
    }
    Write-Host 'Continua en la nueva ventana de administrador.'
    return
}

# ---------- Servicio, carpeta de datos y binarios (leidos del propio servicio de Windows) ----------
if (-not $Servicio) {
    $Servicio = (Get-Service 'postgresql*' | Sort-Object Name -Descending | Select-Object -First 1).Name
}
if (-not $Servicio) { throw 'No se encontro ningun servicio de PostgreSQL instalado.' }
$comando = (Get-CimInstance Win32_Service -Filter "Name='$Servicio'").PathName
if ($comando -notmatch '^"?(.+?)\\pg_ctl\.exe' ) { throw "No se pudo leer la carpeta de PostgreSQL del servicio $Servicio." }
$psql = Join-Path $Matches[1] 'psql.exe'
if ($comando -notmatch '-D\s+"([^"]+)"') { throw "No se pudo leer la carpeta de datos del servicio $Servicio." }
$hba = Join-Path $Matches[1] 'pg_hba.conf'
Write-Host "Servicio: $Servicio"
Write-Host "Archivo:  $hba"

# ---------- Nueva clave ----------
function ConvertTo-Plano([Security.SecureString]$Segura) {
    return [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($Segura))
}
$nueva = Read-Host "Nueva clave para el usuario 'postgres'" -AsSecureString
$repetida = Read-Host 'Repitela' -AsSecureString
$clave = ConvertTo-Plano $nueva
if ($clave -ne (ConvertTo-Plano $repetida)) { throw 'Las claves no coinciden. No se cambio nada.' }
if ($clave.Length -lt 8) { throw 'Usa al menos 8 caracteres. No se cambio nada.' }
# Windows PowerShell 5.1 pasa el texto a psql en ASCII: tildes, enie o espacios se perderian.
if ($clave -notmatch '^[\x21-\x7E]+$') { throw 'Usa solo letras sin tilde, numeros y simbolos (sin enie ni espacios). No se cambio nada.' }

# ---------- Cambio temporal de pg_hba.conf, cambio de clave y restauracion ----------
$respaldo = "$hba.respaldo-" + (Get-Date -Format 'yyyyMMdd-HHmmss')
Copy-Item -LiteralPath $hba -Destination $respaldo
try {
    $temporales = @(
        '# TEMPORAL (restablecer-clave-postgres.ps1): se borra al terminar',
        'host    all    postgres    127.0.0.1/32    trust',
        'host    all    postgres    ::1/128         trust'
    )
    [IO.File]::WriteAllLines($hba, [string[]]($temporales + [IO.File]::ReadAllLines($respaldo)))
    Restart-Service $Servicio

    # La clave viaja por la entrada estandar de psql (no queda en la linea de comandos).
    $literal = $clave.Replace("'", "''")
    "ALTER USER postgres WITH PASSWORD '$literal';" | & $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -q -f -
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL no acepto el cambio de clave (ver mensaje arriba).' }
    Write-Host 'Clave de postgres cambiada.'
} finally {
    Copy-Item -LiteralPath $respaldo -Destination $hba -Force
    Remove-Item -LiteralPath $respaldo
    Restart-Service $Servicio
    Write-Host 'pg_hba.conf restaurado y servicio reiniciado.'
}

# ---------- Base "helpdesk" ----------
if (-not $SinCrearBase) {
    Write-Host ''
    & (Join-Path $PSScriptRoot 'crear-bd-local.ps1') -ClavePostgres $nueva
}
