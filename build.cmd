@ECHO OFF
SETLOCAL ENABLEDELAYEDEXPANSION
ECHO === DCS TCC v2.0 Build Script ===

SET BASE=%~dp0
SET SRC=%BASE%src\main\java
SET RES=%BASE%src\main\resources
SET OUT=%BASE%target\classes
SET LIB=%BASE%lib

IF NOT DEFINED JAVA_HOME (
    IF EXIST "C:\Program Files\Java\jdk-21.0.10" SET JAVA_HOME=C:\Program Files\Java\jdk-21.0.10
)

IF NOT EXIST "%JAVA_HOME%\bin\javac.exe" (
    ECHO JDK nao encontrado. Instale JDK 11+ de https://adoptium.net/
    PAUSE & EXIT /B 1
)

SET JAVAC="%JAVA_HOME%\bin\javac.exe"
SET JAR="%JAVA_HOME%\bin\jar.exe"

IF NOT EXIST "%OUT%" MKDIR "%OUT%"
IF NOT EXIST "%LIB%" MKDIR "%LIB%"

REM Baixar dependencias se nao existirem
CALL :download hikari.jar         https://repo1.maven.org/maven2/com/zaxxer/HikariCP/5.1.0/HikariCP-5.1.0.jar
CALL :download flyway-core.jar    https://repo1.maven.org/maven2/org/flywaydb/flyway-core/10.12.0/flyway-core-10.12.0.jar
CALL :download flyway-pg.jar      https://repo1.maven.org/maven2/org/flywaydb/flyway-database-postgresql/10.12.0/flyway-database-postgresql-10.12.0.jar
CALL :download postgresql.jar     https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.3/postgresql-42.7.3.jar
CALL :download slf4j-api.jar      https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar
CALL :download logback.jar        https://repo1.maven.org/maven2/ch/qos/logback/logback-classic/1.5.6/logback-classic-1.5.6.jar
CALL :download logback-core.jar   https://repo1.maven.org/maven2/ch/qos/logback/logback-core/1.5.6/logback-core-1.5.6.jar
CALL :download jackson.jar        https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-databind/2.17.1/jackson-databind-2.17.1.jar
CALL :download jackson-core.jar   https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-core/2.17.1/jackson-core-2.17.1.jar
CALL :download jackson-ann.jar    https://repo1.maven.org/maven2/com/fasterxml/jackson/core/jackson-annotations/2.17.1/jackson-annotations-2.17.1.jar
CALL :download zxing-core.jar     https://repo1.maven.org/maven2/com/google/zxing/core/3.5.2/core-3.5.2.jar
CALL :download zxing-javase.jar   https://repo1.maven.org/maven2/com/google/zxing/javase/3.5.2/javase-3.5.2.jar

REM Montar classpath com todos os JARs em lib/
SET CP=
FOR %%F IN ("%LIB%\*.jar") DO SET CP=!CP!;%%F

ECHO Compilando fontes Java...
%JAVAC% -encoding UTF-8 -cp "!CP!" -d "%OUT%" ^
  "%SRC%\br\edu\dcs\model\FlightStatus.java" ^
  "%SRC%\br\edu\dcs\model\SeatClass.java" ^
  "%SRC%\br\edu\dcs\model\Seat.java" ^
  "%SRC%\br\edu\dcs\model\Flight.java" ^
  "%SRC%\br\edu\dcs\model\Passenger.java" ^
  "%SRC%\br\edu\dcs\model\Baggage.java" ^
  "%SRC%\br\edu\dcs\model\BoardingPass.java" ^
  "%SRC%\br\edu\dcs\model\bsm\BsmMessageType.java" ^
  "%SRC%\br\edu\dcs\model\bsm\BaggageScanPoint.java" ^
  "%SRC%\br\edu\dcs\model\bsm\BsmMessage.java" ^
  "%SRC%\br\edu\dcs\model\bsm\BaggageScanEvent.java" ^
  "%SRC%\br\edu\dcs\model\anac\ComplianceResult.java" ^
  "%SRC%\br\edu\dcs\model\anac\DangerousGoods.java" ^
  "%SRC%\br\edu\dcs\model\anac\PrmAssistance.java" ^
  "%SRC%\br\edu\dcs\model\anac\WeightBalance.java" ^
  "%SRC%\br\edu\dcs\repository\FlightRepository.java" ^
  "%SRC%\br\edu\dcs\repository\PassengerRepository.java" ^
  "%SRC%\br\edu\dcs\repository\BaggageRepository.java" ^
  "%SRC%\br\edu\dcs\repository\BoardingPassRepository.java" ^
  "%SRC%\br\edu\dcs\db\DatabaseManager.java" ^
  "%SRC%\br\edu\dcs\service\FlightService.java" ^
  "%SRC%\br\edu\dcs\service\CheckInService.java" ^
  "%SRC%\br\edu\dcs\service\BaggageService.java" ^
  "%SRC%\br\edu\dcs\service\BoardingService.java" ^
  "%SRC%\br\edu\dcs\service\EmissionService.java" ^
  "%SRC%\br\edu\dcs\service\bsm\BsmGenerator.java" ^
  "%SRC%\br\edu\dcs\service\bsm\BsmParser.java" ^
  "%SRC%\br\edu\dcs\service\bsm\BsmService.java" ^
  "%SRC%\br\edu\dcs\service\anac\AnacComplianceService.java" ^
  "%SRC%\br\edu\dcs\service\anac\PrmService.java" ^
  "%SRC%\br\edu\dcs\service\anac\WeightBalanceService.java" ^
  "%SRC%\br\edu\dcs\service\AppContext.java" ^
  "%SRC%\br\edu\dcs\ui\DcsTheme.java" ^
  "%SRC%\br\edu\dcs\ui\ThemeManager.java" ^
  "%SRC%\br\edu\dcs\ui\FlightMonitorPanel.java" ^
  "%SRC%\br\edu\dcs\ui\CheckInPanel.java" ^
  "%SRC%\br\edu\dcs\ui\BoardingPanel.java" ^
  "%SRC%\br\edu\dcs\ui\BaggagePanel.java" ^
  "%SRC%\br\edu\dcs\ui\panels\BsmPanel.java" ^
  "%SRC%\br\edu\dcs\ui\panels\CompliancePanel.java" ^
  "%SRC%\br\edu\dcs\ui\panels\WeightBalancePanel.java" ^
  "%SRC%\br\edu\dcs\ui\panels\EmissionPanel.java" ^
  "%SRC%\br\edu\dcs\ui\panels\SeatMapPanel.java" ^
  "%SRC%\br\edu\dcs\ui\LniataPanel.java" ^
  "%SRC%\br\edu\dcs\ui\MainFrame.java" ^
  "%SRC%\br\edu\dcs\Main.java"

IF ERRORLEVEL 1 ( ECHO ERRO na compilacao! & PAUSE & EXIT /B 1 )

ECHO Copiando resources...
IF EXIST "%RES%" XCOPY /E /Y /Q "%RES%\*" "%OUT%\" >NUL 2>&1

ECHO Criando JAR...
SET MANIFEST=%BASE%target\MANIFEST.MF
SET CP_MANIFEST=
FOR %%F IN ("%LIB%\*.jar") DO SET CP_MANIFEST=!CP_MANIFEST! lib/%%~nxF

(
  ECHO Manifest-Version: 1.0
  ECHO Main-Class: br.edu.dcs.Main
  ECHO Class-Path:!CP_MANIFEST!
  ECHO.
) > "%MANIFEST%"

%JAR% cfm "%BASE%target\dcs-tcc.jar" "%MANIFEST%" -C "%OUT%" .
IF ERRORLEVEL 1 ( ECHO ERRO ao criar JAR! & PAUSE & EXIT /B 1 )

ECHO.
ECHO === Build OK: target\dcs-tcc.jar ===
ECHO Para usar com Docker/PostgreSQL: docker compose up -d
ECHO Para executar: run.cmd
PAUSE
EXIT /B 0

:download
IF NOT EXIST "%LIB%\%~1" (
    ECHO Baixando %~1...
    powershell -Command "Invoke-WebRequest -Uri '%~2' -OutFile '%LIB%\%~1'"
)
EXIT /B 0
