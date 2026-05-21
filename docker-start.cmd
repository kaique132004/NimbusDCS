@ECHO OFF
ECHO === DCS TCC — Iniciando PostgreSQL com Docker ===
ECHO.

WHERE docker >NUL 2>&1
IF ERRORLEVEL 1 (
    ECHO Docker nao encontrado. Instale Docker Desktop em https://www.docker.com/products/docker-desktop/
    PAUSE & EXIT /B 1
)

SET BASE=%~dp0
cd /d "%BASE%"

ECHO Iniciando PostgreSQL e pgAdmin...
docker compose up -d

IF ERRORLEVEL 1 (
    ECHO ERRO ao iniciar containers Docker.
    PAUSE & EXIT /B 1
)

ECHO.
ECHO Aguardando PostgreSQL ficar pronto...
timeout /t 5 /nobreak >NUL

ECHO.
ECHO === Servicos iniciados ===
ECHO PostgreSQL: localhost:5432 (user: dcs_user / senha: dcs_pass / db: dcs_db)
ECHO pgAdmin:    http://localhost:5050  (admin@dcs.local / admin)
ECHO.
ECHO Para ativar o banco no DCS, edite src\main\resources\application.properties
ECHO e certifique-se que db.url=jdbc:postgresql://localhost:5432/dcs_db
ECHO.
ECHO Agora execute run.cmd para iniciar o DCS.
PAUSE
