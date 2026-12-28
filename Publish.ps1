param([ValidatePattern('^\d+\.\d+\.\d+$')][string]$Version="1.1.4")
$ErrorActionPreference="Stop"
Set-Location $PSScriptRoot
if(Test-Path "$PSScriptRoot\build\cli\bin\gh.exe"){$env:Path="$PSScriptRoot\build\cli\bin;$env:Path"}
if(-not (Get-Command gh.exe -ErrorAction SilentlyContinue)){
    winget install --id GitHub.cli --exact --source winget
    $env:Path+=";$env:ProgramFiles\GitHub CLI"
}
if(-not (Get-Command gh.exe -ErrorAction SilentlyContinue)){throw "Install GitHub CLI from https://cli.github.com/ and run again."}
gh auth status --hostname github.com
if($LASTEXITCODE -ne 0){
    gh auth login --hostname github.com --web --git-protocol ssh --skip-ssh-key
    if($LASTEXITCODE -ne 0){throw "Sign in failed"}
}
$owner=gh api user --jq ".login"
if($LASTEXITCODE -ne 0 -or !$owner){throw "No GitHub account"}
$repo="$owner/PackStudio-Releases"
$feed="https://github.com/$repo/releases/latest/download"
$tag="v$Version"
Write-Host "Public release https://github.com/$repo $tag"
Write-Host "PackStudio.jar, textures.zip, latest.txt and changes.txt (release notes)"
if((Read-Host "Type PUBLISH to continue") -cne "PUBLISH"){return}
$identity="$HOME\.packstudio-release\public.der"
$pin=Join-Path $PSScriptRoot "publisher.sha256"
if(Test-Path $pin){
    if(!(Test-Path $identity) -or (Get-FileHash $identity).Hash -ne (Get-Content $pin -Raw).Trim()){throw "Restore the original signing key before publishing."}
}
& .\gradlew.bat build "-Pfeed=$feed" "-PreleaseVersion=$Version"
if($LASTEXITCODE -ne 0){throw "Build failed"}
(Get-FileHash $identity).Hash|Set-Content $pin
gh repo view $repo --json name
if($LASTEXITCODE -ne 0){
    gh repo create $repo --public --add-readme
    if($LASTEXITCODE -ne 0){throw "Repository creation failed"}
}
gh release create $tag -R $repo --title "Re-PackStudio $Version" --notes-file changes.txt --latest build/distribution/PackStudio.jar build/distribution/textures.zip build/distribution/latest.txt
if($LASTEXITCODE -ne 0){throw "Release failed"}
Write-Host "$feed/PackStudio.jar"
