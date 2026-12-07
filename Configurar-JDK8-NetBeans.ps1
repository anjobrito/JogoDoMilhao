param([string]$JdkHome = "")

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
try {
    $projectProperties = Join-Path $projectRoot "nbproject\project.properties"
    if (-not (Test-Path -LiteralPath $projectProperties)) {
        throw "O script deve estar na raiz do projeto NetBeans, junto do arquivo build.xml."
    }
    $projectText = [System.IO.File]::ReadAllText($projectProperties)
    if ($projectText -notmatch '(?m)^\s*platform\.active=JDK_1\.8\s*$') {
        throw "O projeto nao esta configurado com platform.active=JDK_1.8. Nenhuma alteracao foi feita."
    }

    if ([string]::IsNullOrWhiteSpace($JdkHome)) {
        Add-Type -AssemblyName System.Windows.Forms
        $dialog = New-Object System.Windows.Forms.FolderBrowserDialog
        $dialog.Description = "Selecione a pasta do JDK 8 com JavaFX (Platform Folder no NetBeans); NAO selecione bin."
        $dialog.ShowNewFolderButton = $false
        if ($dialog.ShowDialog() -ne [System.Windows.Forms.DialogResult]::OK) {
            Write-Host "Cancelado. Nenhuma configuracao foi alterada."
            exit 2
        }
        $JdkHome = $dialog.SelectedPath
    }

    $jdkPath = [System.IO.Path]::GetFullPath($JdkHome.Trim().Trim('"'))
    $java = Join-Path $jdkPath "bin\java.exe"
    $javac = Join-Path $jdkPath "bin\javac.exe"
    $javaFx = Join-Path $jdkPath "jre\lib\ext\jfxrt.jar"

    if (-not (Test-Path -LiteralPath $java -PathType Leaf) -or
        -not (Test-Path -LiteralPath $javac -PathType Leaf)) {
        throw "A pasta selecionada nao contem bin\java.exe e bin\javac.exe. Selecione a pasta do JDK, nao bin ou JRE."
    }
    if (-not (Test-Path -LiteralPath $javaFx -PathType Leaf)) {
        throw "Esse JDK nao contem JavaFX 8 (jre\lib\ext\jfxrt.jar). Instale um JDK 8 FX antes de configurar."
    }
    $release = Join-Path $jdkPath "release"
    if (Test-Path -LiteralPath $release -PathType Leaf) {
        $info = [System.IO.File]::ReadAllText($release)
        if ($info -notmatch 'JAVA_VERSION="?1\.8\.') {
            throw "A pasta escolhida nao e JDK 8. Nenhuma configuracao foi alterada."
        }
    }

    $privateDir = Join-Path $projectRoot "nbproject\private"
    $privatePath = Join-Path $privateDir "private.properties"
    if (-not (Test-Path -LiteralPath $privateDir)) {
        New-Item -Path $privateDir -ItemType Directory -Force | Out-Null
    }

    $existing = ""
    if (Test-Path -LiteralPath $privatePath -PathType Leaf) {
        $existing = [System.IO.File]::ReadAllText($privatePath)
    }

    # Java .properties accepts forward slashes in Windows paths.
    $line = "platforms.JDK_1.8.home=" + $jdkPath.Replace('\', '/')
    $cleaned = [regex]::Replace(
        $existing,
        '(?m)^[ \t]*platforms\.JDK_1\.8\.home[ \t]*=.*(?:\r?\n|$)',
        ""
    ).TrimEnd([char[]]@([char]13,[char]10))
    $nl = [Environment]::NewLine
    $updated = if ($cleaned.Length -eq 0) {
        $line + $nl
    } else {
        $cleaned + $nl + $line + $nl
    }

    if ($updated -ne $existing) {
        if (Test-Path -LiteralPath $privatePath -PathType Leaf) {
            $backup = $privatePath + ".backup-" + (Get-Date -Format "yyyyMMdd-HHmmss")
            Copy-Item -LiteralPath $privatePath -Destination $backup -ErrorAction Stop
            Write-Host "Backup anterior salvo em: $backup"
        }
        [System.IO.File]::WriteAllText(
            $privatePath, $updated, (New-Object System.Text.UTF8Encoding($false))
        )
    }
    $saved = [System.IO.File]::ReadAllText($privatePath)
    if ($saved -notmatch '(?m)^platforms\.JDK_1\.8\.home=') {
        throw "Falha ao gravar platforms.JDK_1.8.home."
    }
    Write-Host ""
    Write-Host "OK: JDK 8 FX configurado em: $jdkPath" -ForegroundColor Green
    Write-Host "Alterado somente: $privatePath"
    Write-Host "Codigo, imagens, sons e historico Git permanecem intactos."
    Write-Host "Feche e reabra o projeto no NetBeans, depois Clean and Build e F6."
    exit 0
} catch {
    Write-Host ("FALHA: " + $_.Exception.Message) -ForegroundColor Red
    Write-Host "Codigo e recursos do jogo nao foram alterados."
    exit 1
}
