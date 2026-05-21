@ECHO OFF
SETLOCAL ENABLEDELAYEDEXPANSION
SET BASE=%~dp0
SET LIB=%BASE%lib
SET JAR=%BASE%target\dcs-tcc.jar

IF NOT DEFINED JAVA_HOME (
    IF EXIST "C:\Program Files\Java\jdk-21.0.10" SET JAVA_HOME=C:\Program Files\Java\jdk-21.0.10
)

IF NOT EXIST "%JAR%" (
    ECHO JAR nao encontrado. Execute build.cmd primeiro.
    PAUSE & EXIT /B 1
)

SET CP="%JAR%"
FOR %%F IN ("%LIB%\*.jar") DO SET CP=!CP!;%%F

ECHO Iniciando DCS v2.0...
ECHO Para banco de dados PostgreSQL: docker compose up -d
ECHO.

"%JAVA_HOME%\bin\java.exe" -cp !CP! br.edu.dcs.Main
PAUSE
