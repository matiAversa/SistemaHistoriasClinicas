package com.example.SistemaHistoriasClinicas.Sistema;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Interpretación de salidas de comandos del sistema operativo. */
public final class SalidasDelSistema {

    private static final Pattern VALOR_REGISTRO = Pattern.compile("REG_(?:EXPAND_)?SZ\\s+(.+)");

    private SalidasDelSistema() {
    }

    /** Valor de una salida de "reg query", por ejemplo "ProgId    REG_SZ    ChromeHTML". */
    public static Optional<String> valorDelRegistro(String salida) {
        Matcher m = VALOR_REGISTRO.matcher(salida);
        return m.find() ? Optional.of(m.group(1).trim()).filter(valor -> !valor.isEmpty()) : Optional.empty();
    }
}
