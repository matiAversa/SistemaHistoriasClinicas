package com.example.SistemaHistoriasClinicas.Licencias;

import java.time.LocalDate;

/** Licencia ya verificada: firmada por el vendedor y emitida para un equipo. */
public record Licencia(String codigoDeEquipo, String cliente, LocalDate emitida) {
}
