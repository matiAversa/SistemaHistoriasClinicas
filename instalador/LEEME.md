# Instaladores

Los instaladores incluyen Java: el comprador no necesita instalar nada más.
`jpackage` solo arma el instalador del sistema donde se ejecuta, así que cada uno se
genera en su propio sistema operativo.

Antes de la primera vez: crear las claves de licencia con `GeneradorLicencias/generar.sh`
(la clave pública tiene que estar en `src/main/resources/licencia/clave-publica.pem`).

## Windows (.exe) — se arma en una PC con Windows

Requisitos: JDK 21 o superior y **WiX Toolset 3.14** (https://wixtoolset.org) con su
carpeta `bin` en el PATH.

```
instalador\construir-windows.bat
```

Al instalar en la PC del comprador:

1. Ejecutar el `.exe` (pide permisos de administrador).
2. En "carpeta de instalación" elegir **`C:\SistemaHistoriasClinicas`**
   (por defecto propone `C:\Program Files\SistemaHistoriasClinicas`).
3. Queda el acceso directo **Historias Clínicas** en el escritorio y en el menú inicio.

Los datos (base, adjuntos, licencia, registros) se guardan siempre en
`C:\SistemaHistoriasClinicas\Datos`, se haya instalado donde se haya instalado el programa.
Desinstalar o actualizar la app **no borra** esa carpeta.

## Linux (.deb) y macOS (.dmg)

```bash
./instalador/construir.sh
```

- Linux: `sudo apt install ./historias-clinicas_1.0.0_amd64.deb`. Queda en el menú de aplicaciones.
- macOS: abrir el `.dmg` y arrastrar la app a Aplicaciones. Sin firma de Apple, la primera vez
  hay que abrirla con clic derecho → Abrir.
- Los datos van a `~/SistemaHistoriasClinicas` (carpeta personal del usuario).

## Resultado

Los instaladores quedan en `target/instalador/salida/`.

## Versión nueva

Cambiar `VERSION` en `construir.sh` y `construir-windows.bat` (formato `1.2.3`).
En Windows **no** cambiar `UPGRADE_UUID`: es lo que hace que la versión nueva reemplace a la anterior.

## Ícono

`instalador/iconos/icono.{ico,png,icns}`. Se generan con `java GenerarIconos.java` desde
esa carpeta; para usar uno propio, reemplazar los tres archivos.
