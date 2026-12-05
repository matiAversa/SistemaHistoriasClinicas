#!/usr/bin/env bash
# Arma el instalador de la app para el sistema donde se ejecuta:
#   Linux -> .deb      macOS -> .dmg
# (El de Windows se arma en Windows con construir-windows.bat.)
# Requisitos: JDK 21 o superior (con jpackage). En Linux además dpkg-deb y fakeroot.
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION="1.0.0"
NOMBRE="Historias Clínicas"
MODULOS="java.se,jdk.unsupported,jdk.crypto.ec,jdk.charsets,jdk.localedata,jdk.zipfs,jdk.management"
SALIDA="target/instalador/salida"

if [ ! -f src/main/resources/licencia/clave-publica.pem ]; then
  echo "ERROR: falta src/main/resources/licencia/clave-publica.pem."
  echo "Ejecutá primero GeneradorLicencias/generar.sh para crear las claves."
  exit 1
fi

echo "==> Compilando la aplicación..."
./mvnw -q -Pinstalador -DskipTests clean package

COMUNES=(
  --name "$NOMBRE"
  --app-version "$VERSION"
  --description "Sistema de historias clínicas"
  --input target/instalador/entrada
  --main-jar historias-clinicas.jar
  --main-class com.example.SistemaHistoriasClinicas.Lanzador
  --add-modules "$MODULOS"
  --dest "$SALIDA"
)

mkdir -p "$SALIDA"
case "$(uname -s)" in
  Linux)
    echo "==> Armando el instalador .deb..."
    jpackage "${COMUNES[@]}" \
      --type deb \
      --icon instalador/iconos/icono.png \
      --linux-package-name historias-clinicas \
      --linux-shortcut \
      --linux-menu-group "Office" \
      --linux-app-category misc
    ;;
  Darwin)
    echo "==> Armando el instalador .dmg..."
    jpackage "${COMUNES[@]}" \
      --type dmg \
      --icon instalador/iconos/icono.icns \
      --mac-package-name "Historias" \
      --mac-package-identifier com.example.historiasclinicas
    ;;
  *)
    echo "Sistema no soportado por este script. En Windows usá instalador\\construir-windows.bat"
    exit 1
    ;;
esac

echo
echo "Instalador generado en $SALIDA:"
ls -1 "$SALIDA"
