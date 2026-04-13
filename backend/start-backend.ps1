$env:JAVA_HOME = "E:\app\jdks\openjdk-21"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

# Required
$env:DEEPSEEK_API_KEY = [System.Environment]::GetEnvironmentVariable('DEEPSEEK_API_KEY', 'User')
$env:LOGO_DEV_TOKEN = [System.Environment]::GetEnvironmentVariable('LOGO_DEV_TOKEN', 'User')

# Optional: uncomment if proxy is needed for Logo.dev / Google Favicon
# $env:HTTPS_PROXY = "http://127.0.0.1:10809"
# $env:HTTP_PROXY = "http://127.0.0.1:10809"

if (-not $env:DEEPSEEK_API_KEY) { Write-Warning "DEEPSEEK_API_KEY is not set" }
if (-not $env:LOGO_DEV_TOKEN) { Write-Warning "LOGO_DEV_TOKEN is not set (will fallback to Google Favicon)" }

Write-Host "Using JAVA_HOME: $env:JAVA_HOME"
java -version

Set-Location $PSScriptRoot
.\mvnw clean spring-boot:run
