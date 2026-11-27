# Starts AI Study Hub: checks what it needs, then the server and the web UI, then opens the browser.
$root = $PSScriptRoot

function Stop-WithHelp($message) {
  Write-Host ''
  Write-Host $message -ForegroundColor Yellow
  Write-Host ''
  Read-Host 'Press Enter to close'
  exit 1
}

if (-not (Test-Path (Join-Path $root 'server\application-local.properties'))) {
  Stop-WithHelp 'Copy server\application-local.example.properties to server\application-local.properties and fill it in.'
}

$ollama = Get-Command ollama -ErrorAction SilentlyContinue
if (-not $ollama) {
  Stop-WithHelp 'Ollama is not installed. Install it from https://ollama.com, then run: ollama pull gemma3:4b'
}
$models = & ollama list 2>$null
if ($LASTEXITCODE -ne 0) {
  Stop-WithHelp 'Ollama is not running. Start the Ollama app, then double-click porneste.cmd again.'
}
if (-not ($models | Select-String -SimpleMatch 'gemma3:4b')) {
  Stop-WithHelp 'Run: ollama pull gemma3:4b'
}

if (-not (Test-Path (Join-Path $root 'web\node_modules'))) {
  Stop-WithHelp 'Run: cd web; npm install'
}

function Start-Part($title, $folder, $command) {
  Start-Process powershell -WorkingDirectory (Join-Path $root $folder) -ArgumentList '-NoExit', '-Command', "`$host.UI.RawUI.WindowTitle='$title'; $command"
}
Start-Part 'AI Study Hub - server' 'server' '.\mvnw.cmd spring-boot:run'
Start-Part 'AI Study Hub - web' 'web' 'npm run dev'
Write-Host 'Starting the server and the web UI...'
Start-Sleep 25
Start-Process 'http://localhost:5173'
