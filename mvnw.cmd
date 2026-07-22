@echo off
setlocal
set "PROJECT_DIR=%~dp0"
set "MAVEN_VERSION=3.9.11"
set "MAVEN_HOME=%PROJECT_DIR%.mvn\cache\apache-maven-%MAVEN_VERSION%"
set "MAVEN_ZIP=%PROJECT_DIR%.mvn\cache\apache-maven-%MAVEN_VERSION%-bin.zip"
set "VALIDATED_JAVA_HOME=%ProgramFiles%\Eclipse Adoptium\jdk-25.0.1.8-hotspot"
if exist "%VALIDATED_JAVA_HOME%\bin\java.exe" set "JAVA_HOME=%VALIDATED_JAVA_HOME%"
if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
  if not exist "%PROJECT_DIR%.mvn\cache" mkdir "%PROJECT_DIR%.mvn\cache"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile '%MAVEN_ZIP%'; Expand-Archive -LiteralPath '%MAVEN_ZIP%' -DestinationPath '%PROJECT_DIR%.mvn\cache' -Force"
  if errorlevel 1 exit /b 1
)
call "%MAVEN_HOME%\bin\mvn.cmd" %*
exit /b %errorlevel%
