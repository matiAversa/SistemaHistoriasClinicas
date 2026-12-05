@echo off
rem Arma el instalador de Windows (.exe) de la app.
rem Requisitos: JDK 21 o superior (con jpackage) y WiX Toolset 3.14 en el PATH.
chcp 65001 >nul
setlocal
cd /d "%~dp0\.."

set "VERSION=1.0.0"
set "NOMBRE=Historias Clínicas"
set "MODULOS=java.se,jdk.unsupported,jdk.crypto.ec,jdk.charsets,jdk.localedata,jdk.zipfs,jdk.management"
set "SALIDA=target\instalador\salida"
rem Identificador fijo: permite que una versión nueva reemplace a la anterior. NO cambiarlo.
set "UPGRADE_UUID=ce898993-0c0e-496a-8c6e-a4077062b8c0"

if not exist "src\main\resources\licencia\clave-publica.pem" (
  echo ERROR: falta src\main\resources\licencia\clave-publica.pem.
  echo Ejecuta primero GeneradorLicencias\generar.bat para crear las claves.
  goto error
)

where jpackage >nul 2>nul || (
  echo ERROR: no se encontro jpackage. Instala un JDK 21 o superior y agregalo al PATH.
  goto error
)
where candle >nul 2>nul || (
  echo ERROR: no se encontro WiX Toolset. Instala WiX 3.14 desde https://wixtoolset.org
  echo y agrega su carpeta bin al PATH.
  goto error
)

echo ==^> Compilando la aplicacion...
call mvnw.cmd -q -Pinstalador -DskipTests clean package || goto error

if not exist "%SALIDA%" mkdir "%SALIDA%"

echo ==^> Armando el instalador .exe...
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
  --install-dir SistemaHistoriasClinicas ^
  --win-dir-chooser ^
  --win-shortcut ^
  --win-menu ^
  --win-menu-group "%NOMBRE%" ^
  --win-upgrade-uuid %UPGRADE_UUID% || goto error

echo.
echo Instalador generado en %SALIDA%:
dir /b "%SALIDA%"
pause
exit /b 0

:error
echo.
echo No se pudo generar el instalador.
pause
exit /b 1
