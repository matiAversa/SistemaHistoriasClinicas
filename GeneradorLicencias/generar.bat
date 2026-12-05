@echo off
rem Ejecuta el generador de licencias (requiere Java 21 o superior).
cd /d "%~dp0"
java GeneradorLicencias.java
pause
