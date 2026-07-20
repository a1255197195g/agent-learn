$env:AI_API_KEY = [System.Environment]::GetEnvironmentVariable('AI_API_KEY', 'Machine')
$env:AI_BASE_URL = [System.Environment]::GetEnvironmentVariable('AI_BASE_URL', 'Machine')
$env:AI_MODEL_NAME = [System.Environment]::GetEnvironmentVariable('AI_MODEL_NAME', 'Machine')
$env:AI_TITLE_MODEL_NAME = [System.Environment]::GetEnvironmentVariable('AI_TITLE_MODEL_NAME', 'Machine')

Write-Host "AI_API_KEY=$env:AI_API_KEY"
Write-Host "AI_BASE_URL=$env:AI_BASE_URL"

Set-Location "C:\Users\58496\Desktop\sse-chat\backend"
& mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8"
