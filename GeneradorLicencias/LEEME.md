# Generador de licencias

Programa de consola **solo para el vendedor**. Nunca se entrega a los compradores.

## Uso

Desde esta carpeta (requiere Java 21 o superior):

```bash
./generar.sh          # Linux / macOS
generar.bat           # Windows (doble clic)
java GeneradorLicencias.java   # en cualquier sistema
```

Pide el **código de equipo** que muestra la app en la computadora del comprador y el
**nombre del cliente**. Devuelve:

- el **código de activación** (texto `HC1....`) para pegar en la app, y
- un archivo `.lic` en `licencias-emitidas/`, que también se puede cargar en la app.

Cada licencia queda anotada en `claves/registro-licencias.csv` (se abre con Excel).

## Primera ejecución

Si no existen claves, las crea en `claves/`:

- `clave-privada.pem`: **secreta**. Firma las licencias. Hacé una copia de respaldo
  fuera de la computadora: si se pierde, no se pueden activar más instalaciones de
  esta versión de la app; si se filtra, cualquiera podría generar licencias.
- `clave-publica.pem`: se copia automáticamente a
  `src/main/resources/licencia/clave-publica.pem` de la app. Después hay que volver
  a compilar la app.

El generador **nunca** reemplaza claves existentes.

`claves/` y `licencias-emitidas/` están en `.gitignore`: no se suben al repositorio.
