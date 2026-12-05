#!/usr/bin/env bash
# Ejecuta el generador de licencias (requiere Java 21 o superior).
cd "$(dirname "$0")" && exec java GeneradorLicencias.java
