param(
    [string]$Profile = "local"
)

# Detect JDK path
if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
    $candidateJbr = "C:\Program Files\JetBrains\IntelliJ IDEA 2026.2.3\jbr"
    if (Test-Path "$candidateJbr\bin\java.exe") {
        $env:JAVA_HOME = $candidateJbr
    }
}

if ($env:JAVA_HOME) {
    $env:PATH = "$env:JAVA_HOME\bin;" + $env:PATH
}

Write-Host "Java Version Configured:"
java -version

$base = $PSScriptRoot
if (-not $base) {
    $base = (Get-Location).Path
}

if ($Profile -eq "dev") {
    $password = Read-Host -Prompt "Enter MySQL root password for 'root'@'localhost' (input will be hidden)" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
    $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    $env:SPRING_PROFILES_ACTIVE = "dev"
} else {
    $env:SPRING_PROFILES_ACTIVE = "local"
    Write-Host "Running with 'local' profile (in-memory H2 database, no MySQL required)."
}

Write-Host "`nStarting CraveFlow Backend with Spring Boot on port 8081..."
cmd /c "`"$base\mvnw.cmd`" `"-Dmaven.multiModuleProjectDirectory=$base`" spring-boot:run"
