# Instaladores

Los instaladores incluyen Java: el comprador no necesita instalar nada más.
`jpackage` solo arma el instalador del sistema donde se ejecuta, así que cada uno se
genera en su propio sistema operativo.

Antes de la primera vez: crear las claves de licencia con `GeneradorLicencias/generar.sh`
**en tu computadora principal** (la clave pública queda en
`src/main/resources/licencia/clave-publica.pem`).

## Windows (.exe)

### Armarlo (en una PC con Windows tuya)

1. Copiá la carpeta del proyecto a la PC (incluye `src\main\resources\licencia\clave-publica.pem`;
   **no** copies `GeneradorLicencias\claves`).
2. Doble clic en `instalador\construir-windows.bat`.
   - Si falta Java 21, .NET Framework 3.5 o WiX, los instala solo con winget
     (pide permiso de administrador y necesita internet la primera vez).
   - Al terminar abre la carpeta con el instalador:
     `target\instalador\salida\Historias Clínicas-1.0.0.exe`.

No ejecutes el generador de licencias en esa PC: crearía claves nuevas y las licencias
que emitas no funcionarían con ese instalador.

### Instalar en la PC del comprador

1. Doble clic en el `.exe`. Si aparece "Windows protegió su PC": **Más información →
   Ejecutar de todas formas** (pasa porque el instalador no tiene firma digital comercial).
2. **Siguiente → Instalar → Sí** (permiso de administrador) → **Finalizar**.
   No hay que elegir nada.
3. Abrir **Historias Clínicas** desde el escritorio y activar (código de equipo ↔ código de
   activación).

- Programa: `C:\Program Files\Historias Clínicas`.
- Datos (base, adjuntos, licencia, registros): `C:\SistemaHistoriasClinicas\Datos`.
  Desinstalar o actualizar la app **no borra** esa carpeta. Es lo que hay que respaldar.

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

Cambiar `VERSION` en `construir.sh` y `construir-windows.bat` (formato `1.2.3`) y ejecutar el
instalador nuevo en la PC del comprador: reemplaza al anterior y conserva datos y licencia.
En Windows **no** cambiar `UPGRADE_UUID`: es lo que hace que la versión nueva reemplace a la anterior.

## Ícono

`instalador/iconos/icono.{ico,png,icns}`. Se generan con `java GenerarIconos.java` desde
esa carpeta; para usar uno propio, reemplazar los tres archivos.
