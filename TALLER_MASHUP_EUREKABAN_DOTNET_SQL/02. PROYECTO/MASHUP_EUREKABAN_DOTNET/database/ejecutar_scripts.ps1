# =====================================================================
# Ejecuta los scripts de database/ en orden contra SQL Server (RDS),
# leyendo host, puerto, usuario y clave del archivo .env del proyecto.
#
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File database\ejecutar_scripts.ps1            # solo prueba la conexión
#   powershell -ExecutionPolicy Bypass -File database\ejecutar_scripts.ps1 -Crear     # crea BD, tablas y datos
#
# Para 03_usuario_app.sql: edite antes la clave dentro del archivo y agréguelo con -ConUsuarioApp.
# =====================================================================
param(
    [switch]$Crear,
    [switch]$ConUsuarioApp,
    [string]$EnvFile = (Join-Path $PSScriptRoot '..\.env')
)

$ErrorActionPreference = 'Stop'

if (-not (Test-Path $EnvFile)) { throw "No existe el archivo .env en $EnvFile" }
$cfg = @{}
foreach ($line in Get-Content $EnvFile -Encoding UTF8) {
    $t = $line.Trim()
    if ($t -eq '' -or $t.StartsWith('#') -or -not $t.Contains('=')) { continue }
    $i = $t.IndexOf('=')
    $cfg[$t.Substring(0, $i).Trim()] = $t.Substring($i + 1).Trim().Trim('"').Trim("'")
}

$server = "$($cfg['EUREKA_DB_HOST']),$(if ($cfg['EUREKA_DB_PORT']) { $cfg['EUREKA_DB_PORT'] } else { '1433' })"
$user = $cfg['EUREKA_DB_USER']
# sqlcmd lee la clave de esta variable: no aparece en la línea de comandos ni en el historial.
$env:SQLCMDPASSWORD = $cfg['EUREKA_DB_PASSWORD']

function Invoke-Sql([string[]]$extra) {
    # -C confía en el certificado TLS de RDS, -N cifra, -b corta ante errores, -f 65001 = UTF-8.
    & sqlcmd -S $server -U $user -C -N -b -f 65001 @extra
    if ($LASTEXITCODE -ne 0) { throw "sqlcmd terminó con código $LASTEXITCODE" }
}

try {
    Write-Host "Probando conexión a $server como $user..." -ForegroundColor Cyan
    Invoke-Sql @('-Q', 'SET NOCOUNT ON; SELECT @@SERVERNAME AS servidor, SERVERPROPERTY(''ProductVersion'') AS version; SELECT name AS bases_de_datos FROM sys.databases ORDER BY name;')

    if (-not $Crear) { Write-Host "Conexión correcta. Use -Crear para ejecutar los scripts." -ForegroundColor Green; return }

    $scripts = '01_schema.sql', '02_datos_prueba.sql', '04_pagos_qr.sql', '05_datos_qr.sql', '06_agencias.sql', '07_cuenta_admin.sql'
    if ($ConUsuarioApp) { $scripts = @('01_schema.sql', '02_datos_prueba.sql', '03_usuario_app.sql') + $scripts[2..5] }

    foreach ($s in $scripts) {
        Write-Host "==> $s" -ForegroundColor Cyan
        Invoke-Sql @('-i', (Join-Path $PSScriptRoot $s))
    }
    Write-Host "Base de datos lista." -ForegroundColor Green
}
finally {
    Remove-Item Env:SQLCMDPASSWORD -ErrorAction SilentlyContinue
}
