<#
.SYNOPSIS
  릴리스 APK 하나를 앱 허브 목록(C:\git\html\apps\apps.json)에 올릴 준비를 한다.

.DESCRIPTION
  1. <Project>\app\build\outputs\apk\release\output-metadata.json 에서 패키지 이름 · 버전을 읽는다.
  2. 서명된 APK인지 확인하고 <저장소 이름>-<버전>.apk 로 복사한 뒤 SHA-256 지문을 잰다.
  3. apps.json 의 해당 앱 줄(packageName 기준, 없으면 새로)을 새 버전 · 주소 · 지문으로 고친다.
  4. GitHub Release를 만드는 gh 명령을 보여 준다. (실행하지 않음: 공개 배포라 직접 실행)

  먼저 그 프로젝트에서 `.\gradlew.bat assembleRelease` 로 릴리스 APK를 만들어 둔다.

.EXAMPLE
  pwsh -File C:\git\AppHub\tools\publish-apk.ps1 -Project C:\git\TakeYourMark -Repo iseohyun/TakeYourMark
#>
param(
    [Parameter(Mandatory)] [string] $Project,
    [Parameter(Mandatory)] [string] $Repo,          # GitHub 저장소 owner/name
    [string] $Name,                                  # 목록에 새로 넣을 때만: 앱 이름
    [string] $Description = "",
    [string] $Icon = "📱",
    [string] $Catalog = "C:\git\html\apps\apps.json"
)
$ErrorActionPreference = "Stop"

$releaseDir = Join-Path $Project "app\build\outputs\apk\release"
$meta = Get-Content (Join-Path $releaseDir "output-metadata.json") -Raw | ConvertFrom-Json
$element = $meta.elements[0]
$packageName = $meta.applicationId
$versionCode = [long]$element.versionCode
$versionName = $element.versionName
$apkPath = Join-Path $releaseDir $element.outputFile

if ($element.outputFile -like "*unsigned*") {
    throw "서명되지 않은 APK입니다. 사용자 gradle.properties에 ISEOHYUN_RELEASE_* 값을 넣고 다시 빌드하세요."
}

$gradle = Get-Content (Join-Path $Project "app\build.gradle.kts") -Raw
$minSdk = if ($gradle -match 'minSdk\s*=\s*(\d+)') { [int]$Matches[1] } else { 26 }

$repoName = $Repo.Split("/")[1]
$tag = "v$versionName"
$fileName = "$repoName-$versionName.apk"
$distPath = Join-Path $releaseDir $fileName
Copy-Item $apkPath $distPath -Force
$sha256 = (Get-FileHash $distPath -Algorithm SHA256).Hash.ToLower()
$apkUrl = "https://github.com/$Repo/releases/download/$tag/$fileName"

$json = Get-Content $Catalog -Raw -Encoding utf8 | ConvertFrom-Json
$entry = $json.apps | Where-Object { $_.packageName -eq $packageName }
if (-not $entry) {
    if (-not $Name) { throw "$packageName 이(가) 목록에 없습니다. -Name 으로 앱 이름을 주세요." }
    $entry = [pscustomobject]@{
        packageName = $packageName; name = $Name; description = $Description; icon = $Icon
        versionCode = 0; versionName = ""; apkUrl = ""; sha256 = ""; minSdk = $minSdk
    }
    $json.apps += $entry
}
if ($versionCode -le [long]$entry.versionCode -and $entry.sha256) {
    throw "versionCode($versionCode)가 목록의 값($($entry.versionCode))보다 커야 합니다. build.gradle.kts에서 올리세요."
}
$entry.versionCode = $versionCode
$entry.versionName = $versionName
$entry.apkUrl = $apkUrl
$entry.sha256 = $sha256
$entry.minSdk = $minSdk

($json | ConvertTo-Json -Depth 5) + "`n" | Set-Content $Catalog -Encoding utf8NoBOM -NoNewline

Write-Host ""
Write-Host "목록을 고쳤습니다: $Catalog"
Write-Host "  $packageName  v$versionName ($versionCode)"
Write-Host "  SHA-256 $sha256"
Write-Host ""
Write-Host "남은 순서 (직접 실행):"
Write-Host "  1) GitHub Release 만들기:"
Write-Host "     gh release create $tag `"$distPath`" --repo $Repo --title `"$tag`" --notes `"$repoName $versionName`""
Write-Host "  2) 홈페이지 저장소(C:\git\html)에서 apps/apps.json 을 커밋하고 푸시"
Write-Host "  순서를 지키세요: APK가 먼저 올라가 있어야 허브에서 받을 수 있습니다."
