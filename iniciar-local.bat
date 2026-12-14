@echo off
cd /d "%~dp0"
rem Solo para pruebas en este computador: base H2 en memoria.
set "JWT_SECRET=clave-local-de-prueba-de-mas-de-32-caracteres"
set "DB_URL="
set "DB_USER="
set "DB_PASSWORD="
set "PORT="
set "USUARIOS_URL="

rem Usa el JDK 21 descargado por IntelliJ, si existe
for /d %%J in ("%USERPROFILE%\.jdks\*21*") do set "JAVA_HOME=%%~J"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where java >nul 2>&1
if errorlevel 1 (
  echo No se encontro Java. Instala el JDK 21 y vuelve a intentar.
  pause
  exit /b 1
)
java -version

echo Preparando Maven. La primera vez necesita internet...
pushd usuarios-service
call mvnw.cmd -v
if errorlevel 1 (
  popd
  pause
  exit /b 1
)
popd

start "usuarios 8081" cmd /k "cd usuarios-service && mvnw.cmd spring-boot:run"
start "tickets 8082" cmd /k "cd tickets-service && mvnw.cmd spring-boot:run"
