param(
    [ValidateSet('build', 'run', 'debug', 'stop', 'check')]
    [string]$Action = 'run',
    [ValidateRange(1024, 65535)]
    [int]$Port = 8080,
    [ValidateRange(1024, 65535)]
    [int]$DebugPort = 5005
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$localRoot = Join-Path $projectRoot '.local'
$configPath = Join-Path $localRoot 'environment.json'
$serverRoot = Join-Path $localRoot 'tomcat'
$statePath = Join-Path $localRoot 'tomcat.json'

function Get-ProjectServer {
    if (!(Test-Path -LiteralPath $statePath)) { return $null }
    $state = Get-Content -LiteralPath $statePath -Raw | ConvertFrom-Json
    $serverProcess = Get-CimInstance Win32_Process -Filter "ProcessId = $($state.processId)" -ErrorAction SilentlyContinue
    # A recycled PID must never stop another Java application.
    if ($serverProcess -and $serverProcess.CommandLine -and
        $serverProcess.CommandLine.Contains("-Dcatalina.base=$serverRoot")) {
        return $state
    }
    return $null
}

function Assert-PortFree([int]$Number) {
    if (Get-NetTCPConnection -State Listen -LocalPort $Number -ErrorAction SilentlyContinue) {
        throw "Port $Number is already in use. Stop its server or choose another port."
    }
}

if ($Action -eq 'stop') {
    $state = Get-ProjectServer
    if ($state) {
        Stop-Process -Id $state.processId -ErrorAction Stop
        Write-Host 'Stopped QuanLyTaiSan Tomcat.'
    } else {
        Write-Host 'QuanLyTaiSan Tomcat is not running.'
    }
    if (Test-Path -LiteralPath $statePath) { Remove-Item -LiteralPath $statePath }
    exit 0
}

if (!(Test-Path -LiteralPath $configPath)) {
    throw "Missing $configPath. Copy scripts/environment.example.json there and set the installed Java, Maven and Tomcat paths."
}
$config = Get-Content -LiteralPath $configPath -Raw | ConvertFrom-Json
$javaExe = Join-Path $config.javaHome 'bin/java.exe'
$mavenExe = Join-Path $config.mavenHome 'bin/mvn.cmd'
$bootstrapJar = Join-Path $config.tomcatHome 'bin/bootstrap.jar'
foreach ($requiredFile in @($javaExe, $mavenExe, $bootstrapJar)) {
    if (!(Test-Path -LiteralPath $requiredFile)) { throw "Required tool not found: $requiredFile" }
}
$env:JAVA_HOME = $config.javaHome
$env:PATH = "$($config.javaHome)\bin;$env:PATH"

if ($Action -eq 'check') {
    & $javaExe -version
    & $mavenExe -version
    & $javaExe -cp (Join-Path $config.tomcatHome 'lib/catalina.jar') org.apache.catalina.util.ServerInfo
    Write-Host "Application: http://localhost:$Port/QuanLyTaiSan/login"
    Write-Host 'Database settings: .local/database.properties (or DB_URL, DB_USER, DB_PASSWORD environment variables).'
    exit 0
}

if ($Action -in @('run', 'debug')) {
    $state = Get-ProjectServer
    if ($state) {
        if ($state.mode -ne $Action -or $state.port -ne $Port -or
            ($Action -eq 'debug' -and $state.debugPort -ne $DebugPort)) {
            throw 'Tomcat is running with different settings. Run the stop task first.'
        }
        Write-Host "Already running: http://localhost:$($state.port)/QuanLyTaiSan/login"
        exit 0
    }
    Assert-PortFree $Port
    if ($Action -eq 'debug') {
        if ($Port -eq $DebugPort) { throw 'HTTP and debug ports must be different.' }
        Assert-PortFree $DebugPort
    }
}

Push-Location $projectRoot
try {
    & $mavenExe --batch-mode --no-transfer-progress package
    if ($LASTEXITCODE -ne 0) { throw "Maven build failed (exit $LASTEXITCODE)." }
} finally {
    Pop-Location
}
if ($Action -eq 'build') { exit 0 }

foreach ($folder in @('conf/Catalina/localhost', 'logs', 'temp', 'webapps', 'work')) {
    New-Item -ItemType Directory -Path (Join-Path $serverRoot $folder) -Force | Out-Null
}
# Each project gets its own Tomcat base and configuration.
foreach ($fileName in @('web.xml', 'catalina.properties', 'logging.properties')) {
    Copy-Item -LiteralPath (Join-Path $config.tomcatHome "conf/$fileName") -Destination (Join-Path $serverRoot "conf/$fileName") -Force
}
$serverXml = @"
<?xml version="1.0" encoding="UTF-8"?>
<Server port="-1">
  <Service name="Catalina">
    <Connector address="127.0.0.1" port="$Port" protocol="HTTP/1.1" connectionTimeout="20000" URIEncoding="UTF-8" />
    <Engine name="Catalina" defaultHost="localhost">
      <Host name="localhost" appBase="webapps" unpackWARs="true" autoDeploy="true" />
    </Engine>
  </Service>
</Server>
"@
Set-Content -LiteralPath (Join-Path $serverRoot 'conf/server.xml') -Value $serverXml -Encoding UTF8
$webappPath = [Security.SecurityElement]::Escape((Join-Path $projectRoot 'target/QuanLyTaiSan').Replace('\', '/'))
$contextXml = "<Context docBase=`"$webappPath`" reloadable=`"true`" />"
Set-Content -LiteralPath (Join-Path $serverRoot 'conf/Catalina/localhost/QuanLyTaiSan.xml') -Value $contextXml -Encoding UTF8

$classpath = "$bootstrapJar;$(Join-Path $config.tomcatHome 'bin/tomcat-juli.jar')"
$javaArguments = @(
    '-Dfile.encoding=UTF-8',
    "-Dquanlytaisan.db.config=$(Join-Path $localRoot 'database.properties')",
    "-Dcatalina.home=$($config.tomcatHome)",
    "-Dcatalina.base=$serverRoot",
    "-Djava.io.tmpdir=$(Join-Path $serverRoot 'temp')",
    '-Djava.util.logging.manager=org.apache.juli.ClassLoaderLogManager',
    "-Djava.util.logging.config.file=$(Join-Path $serverRoot 'conf/logging.properties')"
)
if ($Action -eq 'debug') {
    $javaArguments += "-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:$DebugPort"
}
$javaArguments += @('-cp', $classpath, 'org.apache.catalina.startup.Bootstrap', 'start')
# Start-Process joins arguments into a command line on Windows; quote paths with spaces.
$argumentLine = ($javaArguments | ForEach-Object { '"' + $_ + '"' }) -join ' '
$stdoutPath = Join-Path $serverRoot 'logs/stdout.log'
$stderrPath = Join-Path $serverRoot 'logs/stderr.log'
$serverProcess = Start-Process -FilePath $javaExe -ArgumentList $argumentLine -WorkingDirectory $projectRoot -WindowStyle Hidden -RedirectStandardOutput $stdoutPath -RedirectStandardError $stderrPath -PassThru
@{ processId = $serverProcess.Id; mode = $Action; port = $Port; debugPort = $DebugPort } |
    ConvertTo-Json | Set-Content -LiteralPath $statePath -Encoding UTF8

$url = "http://127.0.0.1:$Port/QuanLyTaiSan/login"
$ready = $false
for ($attempt = 0; $attempt -lt 60; $attempt++) {
    $serverProcess.Refresh()
    if ($serverProcess.HasExited) { break }
    try {
        $response = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2
        if ($response.StatusCode -eq 200) { $ready = $true; break }
    } catch {
        Start-Sleep -Milliseconds 500
    }
}
if (!$ready) {
    if (!$serverProcess.HasExited) { Stop-Process -Id $serverProcess.Id -ErrorAction SilentlyContinue }
    if (Test-Path -LiteralPath $statePath) { Remove-Item -LiteralPath $statePath }
    Get-Content -LiteralPath $stderrPath -Tail 60
    throw "Tomcat did not serve the login page. Check $stderrPath"
}
Write-Host "Ready: http://localhost:$Port/QuanLyTaiSan/login"
if ($Action -eq 'debug') { Write-Host "Java debugger: 127.0.0.1:$DebugPort" }
Write-Host "Logs: $($serverRoot)\logs"
