$ErrorActionPreference = "Stop"

$sdk = "C:\Android\Sdk"
$bt = "$sdk\build-tools\35.0.0"
$androidJar = "$sdk\platforms\android-35\android.jar"
$root = $PSScriptRoot
$buildDir = "$root\build"
$genDir = "$buildDir\gen"
$objDir = "$buildDir\obj"
$resZip = "$buildDir\res.zip"
$unaligned = "$buildDir\unaligned.apk"
$aligned = "$buildDir\aligned.apk"
$finalApk = "$buildDir\qix-launcher.apk"
$keystore = "$root\debug.keystore"

New-Item -ItemType Directory -Force -Path $buildDir, $genDir, $objDir | Out-Null

# 1. Compile resources
$resFiles = Get-ChildItem -Path "$root\res" -Recurse -File | ForEach-Object { $_.FullName }
& "$bt\aapt2.exe" compile -o $resZip @resFiles
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

# 2. Link resources + generate R.java
& "$bt\aapt2.exe" link -o $unaligned `
    -I $androidJar `
    --manifest "$root\AndroidManifest.xml" `
    --java $genDir `
    --auto-add-overlay `
    $resZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

# 3. Compile Java sources
$javaFiles = @(
    Get-ChildItem -Path "$root\src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
    Get-ChildItem -Path $genDir -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
)
& javac -encoding UTF-8 -source 11 -target 11 -classpath $androidJar -d $objDir @javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

# 4. Dex classes
$classFiles = Get-ChildItem -Path $objDir -Recurse -Filter "*.class" | ForEach-Object { $_.FullName }
& "$bt\d8.bat" --min-api 26 --lib $androidJar --output $buildDir @classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

# 5. Pack classes.dex into unaligned.apk (jar uf)
Push-Location $buildDir
& jar uf $unaligned classes.dex
Pop-Location
if ($LASTEXITCODE -ne 0) { throw "jar uf failed" }

# 6. Zipalign
& "$bt\zipalign.exe" -f -p 4 $unaligned $aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

# 7. Sign APK
if (-not (Test-Path $keystore)) {
    $ErrorActionPreference = "Continue"
    & keytool -genkeypair -keystore $keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Qix,O=QuiNC,C=VN" 2>&1 | Out-Null
    $ErrorActionPreference = "Stop"
    if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
}
& "$bt\apksigner.bat" sign --ks $keystore --ks-pass pass:android --key-pass pass:android --out $finalApk $aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

& "$bt\apksigner.bat" verify $finalApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

Get-Item $finalApk | Select-Object Name, FullName, Length
