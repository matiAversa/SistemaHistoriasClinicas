package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Adjuntos.AlmacenamientoDeAdjuntos;
import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import com.example.SistemaHistoriasClinicas.Repositories.ArchivoAdjuntoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.util.List;

@Service
public class ArchivoAdjuntoService {

    private final ArchivoAdjuntoRepository archivoAdjuntoRepository;
    private final AlmacenamientoDeAdjuntos almacenamientoDeAdjuntos;

    public ArchivoAdjuntoService(
            ArchivoAdjuntoRepository archivoAdjuntoRepository,
            AlmacenamientoDeAdjuntos almacenamientoDeAdjuntos) {
        this.archivoAdjuntoRepository = archivoAdjuntoRepository;
        this.almacenamientoDeAdjuntos = almacenamientoDeAdjuntos;
    }

    @Transactional(readOnly = true)
    public List<ArchivoAdjunto> listarPorConsulta(Integer consultaId) {
        if (consultaId == null) {
            return List.of();
        }
        return archivoAdjuntoRepository.findByConsultaId(consultaId);
    }

    /** Ubicación en disco de la copia guardada del adjunto. */
    public Path rutaDe(ArchivoAdjunto adjunto) {
        return almacenamientoDeAdjuntos.resolver(adjunto.getRutaRelativa());
    }
}
