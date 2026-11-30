<#
  LTM-2026 sandbox launcher.

  Vi du:
    .\run.ps1                          # menu, mac dinh de thi random 60 phut
    .\run.ps1 --mode=exam --minutes=60
    .\run.ps1 --mode=proto --proto=TCP
    .\run.ps1 --mode=one --q=TB01SUMD
    .\run.ps1 --list
#>
[CmdletBinding()]
param([Parameter(ValueFromRemainingArguments = $true)] [string[]] $CliArgs)

$ErrorActionPreference = 'Stop'
if (-not $CliArgs) { $CliArgs = @() }
try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }

$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$repo = Split-Path -Parent $here
$out  = Join-Path $here 'out'
$src  = Join-Path $here 'src'

# ---- tim JDK ----
function Find-Jdk {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
        return (Join-Path $env:JAVA_HOME 'bin')
    }
    $c = Get-Command javac -ErrorAction SilentlyContinue
    if ($c) { return (Split-Path -Parent $c.Source) }
    foreach ($base in @("$env:USERPROFILE\.jdks", 'C:\Program Files\Java',
                        'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Microsoft')) {
        if (-not (Test-Path $base)) { continue }
        $hit = Get-ChildItem $base -Directory -ErrorAction SilentlyContinue |
               Where-Object { Test-Path (Join-Path $_.FullName 'bin\javac.exe') } |
               Sort-Object Name -Descending | Select-Object -First 1
        if ($hit) { return (Join-Path $hit.FullName 'bin') }
    }
    return $null
}

$bin = Find-Jdk
if (-not $bin) {
    Write-Host 'Khong tim thay JDK (can javac). Dat JAVA_HOME roi chay lai.' -ForegroundColor Red
    exit 1
}
Write-Host "JDK: $bin" -ForegroundColor DarkGray

# ---- cac model / interface dung chung voi bai lam cua sinh vien ----
# Phai la CHINH nhung file trong repo, de serialVersionUID va field khop tuyet doi.
$shared = @(
    'code\TCP\Laptop.java', 'code\TCP\Customer.java',
    'code\UDP\Student.java', 'code\UDP\Employee.java', 'code\UDP\Product.java', 'code\UDP\PricedProduct.java',
    'code\RMI\Student.java', 'code\RMI\Book.java', 'code\RMI\Employee.java',
    'code\RMI\DataService.java', 'code\RMI\CharacterService.java', 'code\RMI\ByteService.java', 'code\RMI\ObjectService.java'
) | ForEach-Object { Join-Path $repo $_ }

foreach ($f in $shared) {
    if (-not (Test-Path $f)) {
        Write-Host "Thieu file dung chung: $f" -ForegroundColor Red
        exit 1
    }
}

# ---- build neu can ----
$sources = @($shared) + @(Get-ChildItem $src -Recurse -Filter *.java | Select-Object -ExpandProperty FullName)
$newestSrc = ($sources | ForEach-Object { (Get-Item $_).LastWriteTimeUtc } | Sort-Object -Descending | Select-Object -First 1)
$stamp = Join-Path $out '.built'
$needBuild = $true
if ((Test-Path $stamp) -and (Test-Path (Join-Path $out 'judge\Sandbox.class'))) {
    if ((Get-Item $stamp).LastWriteTimeUtc -ge $newestSrc) { $needBuild = $false }
}

if ($needBuild) {
    Write-Host 'Bien dich...' -ForegroundColor DarkGray
    New-Item -ItemType Directory -Force $out | Out-Null
    & (Join-Path $bin 'javac.exe') -d $out -encoding UTF-8 -nowarn @sources
    if ($LASTEXITCODE -ne 0) {
        Write-Host 'Bien dich that bai.' -ForegroundColor Red
        exit 1
    }
    Set-Content -Path $stamp -Value (Get-Date -Format o) -Encoding utf8
}

# ---- chay ----
$jvm = @(
    '-Dfile.encoding=UTF-8',
    '-Dsun.stdout.encoding=UTF-8',
    '-Djava.rmi.server.hostname=127.0.0.1'
)
& (Join-Path $bin 'java.exe') @jvm -cp $out judge.Sandbox @CliArgs
exit $LASTEXITCODE
