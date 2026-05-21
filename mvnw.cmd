@REM Maven Wrapper script for Windows
@REM Downloads Maven automatically if not installed

@ECHO OFF
SETLOCAL

SET MAVEN_PROJECTBASEDIR=%~dp0
SET WRAPPER_PROPERTIES="%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.properties"

SET MAVEN_VERSION=3.9.6
SET MAVEN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%
SET MVN_CMD="%MAVEN_HOME%\bin\mvn.cmd"

IF NOT EXIST %MVN_CMD% (
    ECHO Baixando Apache Maven %MAVEN_VERSION%...
    SET MAVEN_ZIP_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VERSION%/apache-maven-%MAVEN_VERSION%-bin.zip
    SET MAVEN_ZIP=%TEMP%\apache-maven-%MAVEN_VERSION%-bin.zip

    powershell -Command "Invoke-WebRequest -Uri '%MAVEN_ZIP_URL%' -OutFile '%MAVEN_ZIP%'" 2>NUL
    IF ERRORLEVEL 1 (
        ECHO Falha ao baixar Maven. Instale em https://maven.apache.org/download.cgi
        EXIT /B 1
    )

    IF NOT EXIST "%USERPROFILE%\.m2\wrapper\dists" MKDIR "%USERPROFILE%\.m2\wrapper\dists"
    powershell -Command "Expand-Archive -Path '%MAVEN_ZIP%' -DestinationPath '%USERPROFILE%\.m2\wrapper\dists' -Force"
    IF ERRORLEVEL 1 (
        ECHO Falha ao extrair Maven.
        EXIT /B 1
    )
    DEL "%MAVEN_ZIP%"
    ECHO Maven instalado em %MAVEN_HOME%
)

%MVN_CMD% %*
