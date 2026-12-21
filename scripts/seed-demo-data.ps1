<#
  Adds a few demo titles through the gateway. Safe to run more than once: titles that already exist are skipped.
  Usage:  .\scripts\seed-demo-data.ps1            (gateway on http://localhost:8080)
          .\scripts\seed-demo-data.ps1 -BaseUrl http://streamforge.localtest.me
#>
param([string]$BaseUrl = "http://localhost:8080")

$login = Invoke-RestMethod -Method Post -Uri "$BaseUrl/auth/login" -ContentType "application/json" `
    -Body '{"username":"admin","password":"admin123"}'
$headers = @{ Authorization = "Bearer $($login.accessToken)" }

$existing = @(Invoke-RestMethod -Uri "$BaseUrl/api/v1/titles" -Headers $headers) | ForEach-Object { $_.name }

$titles = @(
    @{ name = "Dark Matter";    genre = "Sci-Fi";  releaseYear = 2024; description = "A sci-fi thriller about physicists chasing a mysterious signal from deep space." },
    @{ name = "Orbit Break";    genre = "Sci-Fi";  releaseYear = 2025; description = "Astronauts on a failing space station race to fix a signal that could end the mission." },
    @{ name = "Kitchen Rivals"; genre = "Reality"; releaseYear = 2023; description = "A cooking competition where chefs battle for a restaurant of their own." },
    @{ name = "Midnight Court"; genre = "Drama";   releaseYear = 2022; description = "A courtroom drama about a young lawyer defending an unlikely client." }
)

foreach ($title in $titles) {
    if ($existing -contains $title.name) {
        Write-Host "skipped (already exists): $($title.name)"
        continue
    }
    Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/v1/titles" -Headers $headers `
        -ContentType "application/json" -Body ($title | ConvertTo-Json) | Out-Null
    Write-Host "added: $($title.name)"
}
