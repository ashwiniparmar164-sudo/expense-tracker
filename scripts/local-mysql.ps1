<#
.SYNOPSIS
    Runs a private MySQL 8 instance for Expense Tracker without admin rights or a Windows service.

.DESCRIPTION
    Uses the MySQL Server binaries you already have installed, with its own data folder under
    your user profile. Nothing in the project or in your main MySQL install is changed.

      init    one-time: create the data folder, generate random passwords, create the
              expense_tracker database and expense_user, and set DB_PASSWORD for your user
      start   start the server in the background (listens on 127.0.0.1 only)
      stop    shut the server down cleanly
      status  show whether it is running

    Passwords are generated randomly and stored only in the data folder (root.cnf,
    credentials.txt), never in the project.

    Optional environment variables:
      MYSQL_BIN_DIR   folder holding mysqld.exe (default: C:\Program Files\MySQL\MySQL Server 8.0\bin)
      ET_MYSQL_DIR    instance folder            (default: %LOCALAPPDATA%\expense-tracker-mysql)
      ET_MYSQL_PORT   port                       (default: 3306)

.EXAMPLE
    .\scripts\local-mysql.ps1 init
    .\scripts\local-mysql.ps1 start
#>
param(
    [Parameter(Position = 0)]
    [ValidateSet('init', 'start', 'stop', 'status')]
    [string]$Action = 'status'
)

$ErrorActionPreference = 'Stop'

$BinDir = if ($env:MYSQL_BIN_DIR) { $env:MYSQL_BIN_DIR } else { 'C:\Program Files\MySQL\MySQL Server 8.0\bin' }
$Base   = if ($env:ET_MYSQL_DIR)  { $env:ET_MYSQL_DIR }  else { Join-Path $env:LOCALAPPDATA 'expense-tracker-mysql' }
$Port   = if ($env:ET_MYSQL_PORT) { [int]$env:ET_MYSQL_PORT } else { 3306 }

$Mysqld     = Join-Path $BinDir 'mysqld.exe'
$Mysql      = Join-Path $BinDir 'mysql.exe'
$MysqlAdmin = Join-Path $BinDir 'mysqladmin.exe'
$DataDir    = Join-Path $Base 'data'
$Config     = Join-Path $Base 'my.ini'
$RootCnf    = Join-Path $Base 'root.cnf'
$CredFile   = Join-Path $Base 'credentials.txt'
$ErrorLog   = Join-Path $Base 'mysqld.err'

function Test-Port {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        return ($async.AsyncWaitHandle.WaitOne(500) -and $client.Connected)
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

function Wait-Port([bool]$Up, [int]$Seconds = 60) {
    for ($i = 0; $i -lt $Seconds * 2; $i++) {
        if ((Test-Port) -eq $Up) { return $true }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

function New-Secret([int]$Length = 24) {
    $chars = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789'.ToCharArray()
    $bytes = New-Object byte[] $Length
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })
}

function Write-Ascii([string]$Path, [string]$Text) {
    [System.IO.File]::WriteAllText($Path, $Text, (New-Object System.Text.UTF8Encoding($false)))
}

function Invoke-Sql([string]$Sql, [string[]]$ExtraArgs = @()) {
    $Sql | & $Mysql @ExtraArgs --protocol=TCP --host=127.0.0.1 --port=$Port --batch
    if ($LASTEXITCODE -ne 0) { throw "mysql client failed (exit $LASTEXITCODE)" }
}

function Start-Server {
    if (Test-Port) { Write-Host "MySQL is already running on 127.0.0.1:$Port"; return }
    if (-not (Test-Path $Config)) { throw "Not initialised yet. Run: .\scripts\local-mysql.ps1 init" }
    Start-Process -FilePath $Mysqld -ArgumentList "--defaults-file=`"$Config`"" -WindowStyle Hidden | Out-Null
    if (-not (Wait-Port $true)) { throw "MySQL did not start. See $ErrorLog" }
    Write-Host "MySQL started on 127.0.0.1:$Port (data: $DataDir)"
}

function Stop-Server {
    if (-not (Test-Port)) { Write-Host 'MySQL is not running'; return }
    & $MysqlAdmin "--defaults-extra-file=$RootCnf" --protocol=TCP --host=127.0.0.1 --port=$Port shutdown
    if (-not (Wait-Port $false)) { throw 'MySQL did not stop within 60 seconds' }
    Write-Host 'MySQL stopped'
}

if (-not (Test-Path $Mysqld)) {
    throw "mysqld.exe not found in '$BinDir'. Install MySQL Server 8 or set MYSQL_BIN_DIR."
}

switch ($Action) {
    'init' {
        if (Test-Path (Join-Path $DataDir 'mysql')) {
            Write-Host "Already initialised at $Base. Use 'start'."
            return
        }
        if (Test-Port) { throw "Port $Port is already in use. Set ET_MYSQL_PORT to a free port." }

        New-Item -ItemType Directory -Force -Path $Base | Out-Null
        $fwdBase = $Base -replace '\\', '/'
        Write-Ascii $Config @"
[mysqld]
datadir=$fwdBase/data
port=$Port
bind-address=127.0.0.1
mysqlx=OFF
log-error=$fwdBase/mysqld.err
character-set-server=utf8mb4
collation-server=utf8mb4_unicode_ci
default-time-zone=+00:00
"@

        Write-Host 'Initialising data folder...'
        & $Mysqld "--defaults-file=$Config" --initialize-insecure
        if ($LASTEXITCODE -ne 0) { throw "mysqld --initialize failed. See $ErrorLog" }

        Start-Server

        $rootPassword = New-Secret
        $appPassword  = New-Secret
        # Fresh instance: root has no password and listens on localhost only. Lock it down first.
        Invoke-Sql "ALTER USER 'root'@'localhost' IDENTIFIED BY '$rootPassword';" @('--user=root', '--skip-password')

        Write-Ascii $RootCnf "[client]`r`nuser=root`r`npassword=$rootPassword`r`n"
        Invoke-Sql @"
CREATE DATABASE IF NOT EXISTS expense_tracker CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'expense_user'@'localhost' IDENTIFIED BY '$appPassword';
GRANT ALL PRIVILEGES ON expense_tracker.* TO 'expense_user'@'localhost';
FLUSH PRIVILEGES;
"@ @("--defaults-extra-file=$RootCnf")

        Write-Ascii $CredFile @"
Expense Tracker local MySQL (generated $(Get-Date -Format s))
Host:          127.0.0.1:$Port
Root user:     root / $rootPassword
App database:  expense_tracker
App user:      expense_user / $appPassword
"@
        [Environment]::SetEnvironmentVariable('DB_PASSWORD', $appPassword, 'User')
        if ($Port -ne 3306) {
            [Environment]::SetEnvironmentVariable('DB_URL', "jdbc:mysql://localhost:$Port/expense_tracker?serverTimezone=UTC&characterEncoding=UTF-8", 'User')
        }
        $env:DB_PASSWORD = $appPassword

        Write-Host ''
        Write-Host "Done. Database 'expense_tracker' and user 'expense_user' created."
        Write-Host "Passwords saved to: $CredFile"
        Write-Host 'DB_PASSWORD was set for your Windows user (open a new terminal to pick it up).'
    }
    'start'  { Start-Server }
    'stop'   { Stop-Server }
    'status' {
        if (Test-Port) { Write-Host "Running on 127.0.0.1:$Port (data: $DataDir)" }
        elseif (Test-Path $Config) { Write-Host "Stopped. Start with: .\scripts\local-mysql.ps1 start" }
        else { Write-Host "Not initialised. Run: .\scripts\local-mysql.ps1 init" }
    }
}
