package com.example.SistemaHistoriasClinicas.Licencias;

/** El código o archivo de licencia no sirve para esta computadora. El mensaje es para el usuario. */
public class LicenciaInvalidaException extends Exception {

    public LicenciaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
