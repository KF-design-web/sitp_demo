$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$lines = Get-Content (Join-Path $root '.env')

function Val($key) {
    $line = $lines | Where-Object { $_ -like "$key=*" } | Select-Object -First 1
    if (-not $line) { throw "$key is missing from .env" }
    return $line.Substring($key.Length + 1).Trim()
}

$rclone = Get-Command rclone -ErrorAction SilentlyContinue
if ($rclone) {
    $exe = $rclone.Source
} else {
    $exe = Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Filter rclone.exe -Recurse -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName
}
if (-not $exe) { throw "rclone is not installed. Run: winget install Rclone.Rclone" }

$data = Join-Path $root '.s3data'
New-Item -ItemType Directory -Force $data | Out-Null

Write-Host "S3 store on http://127.0.0.1:9000  (bucket from .env, data in $data)"
& $exe serve s3 --auth-key "$(Val 'STORAGE_ACCESS_KEY'),$(Val 'STORAGE_SECRET_KEY')" --addr 127.0.0.1:9000 ":local:$data"
