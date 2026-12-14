$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (Test-Path ".\gradlew.bat") { Write-Host "Gradle wrapper already exists."; exit 0 }
$version = "9.3.1"
$properties = Get-Content ".\gradle\wrapper\gradle-wrapper.properties" -Raw
if ($properties -notmatch "gradle-9\.3\.1-bin\.zip") { throw "Gradle version changed. Check wrapper properties." }
if (-not $env:JAVA_HOME) {
    $jbr = Join-Path $env:ProgramFiles "Android\Android Studio\jbr"
    if (Test-Path "$jbr\bin\java.exe") { $env:JAVA_HOME = $jbr }
}
if (-not $env:JAVA_HOME -and -not (Get-Command java.exe -ErrorAction SilentlyContinue)) { throw "Install Android Studio or configure JAVA_HOME first." }
$cache = Join-Path $env:LOCALAPPDATA "FiberClash\gradle-bootstrap"
New-Item -ItemType Directory -Force $cache | Out-Null
$url = "https://services.gradle.org/distributions/gradle-$version-bin.zip"
$zip = Join-Path $cache "gradle-$version-bin.zip"
$expected = (Invoke-RestMethod "$url.sha256").ToString().Trim()
if ($expected -notmatch "^[a-fA-F0-9]{64}$") { throw "Unexpected Gradle checksum format." }
if (-not (Test-Path $zip) -or (Get-FileHash $zip -Algorithm SHA256).Hash -ne $expected) {
    Invoke-WebRequest -UseBasicParsing $url -OutFile $zip
}
if ((Get-FileHash $zip -Algorithm SHA256).Hash -ne $expected) { throw "Gradle archive checksum mismatch." }
$gradle = Join-Path $cache "gradle-$version\bin\gradle.bat"
if (-not (Test-Path $gradle)) { Expand-Archive -Path $zip -DestinationPath $cache -Force }
$tempProject = Join-Path $cache "wrapper-bootstrap"
New-Item -ItemType Directory -Force $tempProject | Out-Null
Set-Content -Path "$tempProject\settings.gradle" -Value "rootProject.name = 'wrapper-bootstrap'" -Encoding ASCII
& $gradle --no-daemon -p $tempProject wrapper --gradle-version $version --distribution-type bin
if ($LASTEXITCODE -ne 0) { throw "Gradle wrapper creation failed." }
Copy-Item "$tempProject\gradlew" ".\gradlew" -Force
Copy-Item "$tempProject\gradlew.bat" ".\gradlew.bat" -Force
Copy-Item "$tempProject\gradle\wrapper\gradle-wrapper.jar" ".\gradle\wrapper\gradle-wrapper.jar" -Force
Write-Host "Wrapper generated. Open FiberClash in Android Studio and sync Gradle."
Write-Host "Install the requested Android SDK. Build with Run or .\gradlew.bat :app:assembleDebug."
