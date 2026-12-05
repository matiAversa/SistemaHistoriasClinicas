@echo off
rem ===========================================================================
rem  Arma el instalador de Windows (.exe) de la app. Doble clic y esperar.
rem
rem  Si a esta PC le falta algo, lo instala solo (pide permiso de administrador):
rem    - Java 21 (Eclipse Temurin), con jpackage
rem    - .NET Framework 3.5 (lo necesita WiX)
rem    - WiX Toolset 3
rem  Usa winget, que viene con Windows 10/11. Necesita internet la primera vez.
rem
rem  Nota: se usan lineas sueltas con "goto" en lugar de bloques entre parentesis,
rem  porque rutas como "Program Files (x86)" rompen esos bloques en cmd.
rem ===========================================================================
chcp 65001 >nul
setlocal EnableExtensions
cd /d "%~dp0\.."

set "VERSION=1.0.0"
set "NOMBRE=Historias Clínicas"
set "MODULOS=java.se,jdk.unsupported,jdk.crypto.ec,jdk.charsets,jdk.localedata,jdk.zipfs,jdk.management"
set "SALIDA=target\instalador\salida"
rem Identificador fijo: permite que una versión nueva reemplace a la anterior. NO cambiarlo.
set "UPGRADE_UUID=ce898993-0c0e-496a-8c6e-a4077062b8c0"

if not exist "src\main\resources\licencia\clave-publica.pem" goto falta_clave

rem ------------------------------------------------------- 1. Herramientas
call :buscar_java
call :buscar_wix
if defined JAVA_OK if defined WIX_OK goto herramientas_listas

echo Faltan herramientas para armar el instalador:
if not defined JAVA_OK echo   - Java 21
if not defined WIX_OK echo   - WiX Toolset 3 y .NET Framework 3.5
echo.

net session >nul 2>&1
if errorlevel 1 goto pedir_administrador

where winget >nul 2>nul
if errorlevel 1 goto sin_winget

if defined JAVA_OK goto java_listo
echo ==^> Instalando Java 21 [Eclipse Temurin]...
winget install --id EclipseAdoptium.Temurin.21.JDK -e --silent --accept-package-agreements --accept-source-agreements
call :buscar_java
if not defined JAVA_OK goto error_java
:java_listo

if defined WIX_OK goto wix_listo
echo ==^> Activando .NET Framework 3.5 [puede tardar varios minutos]...
dism /Online /Enable-Feature /FeatureName:NetFx3 /All /NoRestart /Quiet
if errorlevel 3010 goto net_listo
if errorlevel 1 echo AVISO: no se pudo activar .NET Framework 3.5 automaticamente. Se sigue igual.
:net_listo
echo ==^> Instalando WiX Toolset 3...
winget install --id WiXToolset.WiXToolset -e --silent --accept-package-agreements --accept-source-agreements
call :buscar_wix
if not defined WIX_OK goto error_wix
:wix_listo

:herramientas_listas
echo Java: %JAVA_HOME%
for /f "delims=" %%C in ('where candle') do set "CANDLE=%%~dpC"
echo WiX:  %CANDLE%
echo.

rem ------------------------------------------------------- 2. Compilar
echo ==^> Compilando la aplicacion...
call mvnw.cmd -q -Pinstalador -DskipTests clean package
if errorlevel 1 goto error

rem ------------------------------------------------------- 3. Instalador
if not exist "%SALIDA%" mkdir "%SALIDA%"
echo ==^> Armando el instalador .exe [tarda unos minutos]...
jpackage ^
  --type exe ^
  --name "%NOMBRE%" ^
  --app-version %VERSION% ^
  --description "Sistema de historias clínicas" ^
  --icon instalador\iconos\icono.ico ^
  --input target\instalador\entrada ^
  --main-jar historias-clinicas.jar ^
  --main-class com.example.SistemaHistoriasClinicas.Lanzador ^
  --add-modules %MODULOS% ^
  --dest "%SALIDA%" ^
  --win-shortcut ^
  --win-menu ^
  --win-menu-group "%NOMBRE%" ^
  --win-upgrade-uuid %UPGRADE_UUID%
if errorlevel 1 goto error

echo.
echo ===========================================================
echo  Instalador generado en %SALIDA%:
dir /b "%SALIDA%"
echo ===========================================================
start "" explorer "%SALIDA%"
pause
exit /b 0

rem =======================================================================
rem  Subrutinas
rem =======================================================================

:buscar_java
rem Solo JDK 21 o superior en las carpetas habituales (no se confia en un
rem JAVA_HOME previo, que podria ser una version vieja sin jpackage).
set "JAVA_OK="
set "JAVA_HOME="
for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-2*") do if exist "%%~D\bin\jpackage.exe" set "JAVA_HOME=%%~D"
if not defined JAVA_HOME for /d %%D in ("%ProgramFiles%\Microsoft\jdk-2*") do if exist "%%~D\bin\jpackage.exe" set "JAVA_HOME=%%~D"
if not defined JAVA_HOME for /d %%D in ("%ProgramFiles%\Java\jdk-2*") do if exist "%%~D\bin\jpackage.exe" set "JAVA_HOME=%%~D"
if not defined JAVA_HOME goto :eof
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "JAVA_OK=1"
goto :eof

:buscar_wix
set "WIX_OK="
where candle >nul 2>nul && goto wix_en_path
if defined WIX if exist "%WIX%\bin\candle.exe" set "PATH=%WIX%\bin;%PATH%"
where candle >nul 2>nul && goto wix_en_path
for /d %%D in ("%ProgramFiles(x86)%\WiX Toolset v3*") do if exist "%%~D\bin\candle.exe" set "PATH=%%~D\bin;%PATH%"
where candle >nul 2>nul && goto wix_en_path
goto :eof
:wix_en_path
set "WIX_OK=1"
goto :eof

rem =======================================================================
rem  Errores
rem =======================================================================

:pedir_administrador
echo Para instalar lo que falta se necesitan permisos de administrador.
echo Se va a abrir otra ventana: acepta el aviso de Windows y segui ahi.
powershell -NoProfile -ExecutionPolicy Bypass -Command "Start-Process -FilePath '%~f0' -Verb RunAs"
exit /b 0

:falta_clave
echo ERROR: falta src\main\resources\licencia\clave-publica.pem.
echo Copiala desde la computadora donde tenes el generador de licencias.
echo NO ejecutes el generador en esta PC: crearia claves nuevas y las licencias
echo que emitas no funcionarian con este instalador.
goto error

:sin_winget
echo ERROR: esta PC no tiene winget [Instalador de aplicacion de Windows].
echo Instalalo desde Microsoft Store buscando "Instalador de aplicacion", o instala a mano:
echo   - Java 21:  https://adoptium.net
echo   - WiX 3.14: https://github.com/wixtoolset/wix3/releases
echo y volve a ejecutar este script.
goto error

:error_java
echo ERROR: no se pudo instalar Java 21. Instalalo a mano desde https://adoptium.net
echo [Temurin 21, Windows x64, .msi] y volve a ejecutar este script.
goto error

:error_wix
echo ERROR: no se pudo instalar WiX Toolset. Instalalo a mano [wix314.exe] desde
echo https://github.com/wixtoolset/wix3/releases y volve a ejecutar este script.
goto error

:error
echo.
echo No se pudo generar el instalador.
pause
exit /b 1
