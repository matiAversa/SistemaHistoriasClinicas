package com.example.SistemaHistoriasClinicas.Models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Archivo adjunto a una consulta. El archivo se copia a la carpeta de adjuntos de
 * la aplicación; acá solo se guarda su nombre original y la ruta de la copia,
 * relativa a esa carpeta.
 */
@Entity
public class ArchivoAdjunto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_consulta", nullable = false)
    private Consulta consulta;

    @Column(nullable = false, length = 1000)
    private String nombreOriginal;

    @Column(nullable = false, length = 1000)
    private String rutaRelativa;

    public ArchivoAdjunto() {
    }

    public ArchivoAdjunto(Consulta consulta, String nombreOriginal, String rutaRelativa) {
        this.consulta = consulta;
        this.nombreOriginal = nombreOriginal;
        this.rutaRelativa = rutaRelativa;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Consulta getConsulta() {
        return consulta;
    }

    public void setConsulta(Consulta consulta) {
        this.consulta = consulta;
    }

    public String getNombreOriginal() {
        return nombreOriginal;
    }

    public void setNombreOriginal(String nombreOriginal) {
        this.nombreOriginal = nombreOriginal;
    }

    public String getRutaRelativa() {
        return rutaRelativa;
    }

    public void setRutaRelativa(String rutaRelativa) {
        this.rutaRelativa = rutaRelativa;
    }
}
