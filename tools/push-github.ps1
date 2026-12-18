param(
    [string]$Owner = 'jaliltoosi',
    [string]$Repo = 'DebtManager',
    [string]$TokenFile = 'C:\dev\gh_token.txt',
    [switch]$Private
)
# Push the local repository to GitHub.
# The token is read from a file OUTSIDE the repository and is never written into the project.
$ErrorActionPreference = 'Stop'
$git = 'C:\dev\git\cmd\git.exe'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not (Test-Path $TokenFile)) { throw "Token file not found: $TokenFile" }
$token = (Get-Content $TokenFile -Raw).Trim()
if (-not $token) { throw "Token file is empty" }

$headers = @{ Authorization = "Bearer $token"; 'User-Agent' = 'debtmanager-push'; Accept = 'application/vnd.github+json' }

# 1) make sure the repository exists
$exists = $true
try {
    Invoke-RestMethod -Uri "https://api.github.com/repos/$Owner/$Repo" -Headers $headers -Method Get | Out-Null
} catch {
    $exists = $false
}
if (-not $exists) {
    $body = @{ name = $Repo; description = 'Debt Manager - Persian RTL Android app for debts and installments'; private = [bool]$Private; has_issues = $true } | ConvertTo-Json
    Invoke-RestMethod -Uri 'https://api.github.com/user/repos' -Headers $headers -Method Post -Body $body -ContentType 'application/json; charset=utf-8' | Out-Null
    Write-Output "created repository $Owner/$Repo"
} else {
    Write-Output "repository $Owner/$Repo already exists"
}

# 2) configure remote without printing the token
$remotes = @(& $git remote)
if ($remotes -contains 'origin') { & $git remote set-url origin "https://github.com/$Owner/$Repo.git" }
else { & $git remote add origin "https://github.com/$Owner/$Repo.git" }
& $git config credential.helper ''
$env:GIT_ASKPASS = 'echo'
$env:GIT_TERMINAL_PROMPT = '0'
$b64 = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("x-access-token:$token"))
# git progress is written to stderr; keep it non-terminating and check the exit code instead
$prevEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
& $git -c "http.extraHeader=Authorization: Basic $b64" push -u origin HEAD:main 2>&1 | ForEach-Object { "$_" -replace [regex]::Escape($token), '***' }
$pushCode = $LASTEXITCODE
$ErrorActionPreference = $prevEap
if ($pushCode -ne 0) { throw "git push failed" }
Write-Output "done: https://github.com/$Owner/$Repo"
