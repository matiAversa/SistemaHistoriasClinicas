package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Adjuntos.AlmacenamientoDeAdjuntos;
import com.example.SistemaHistoriasClinicas.Adjuntos.TipoDeArchivo;
import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Repositories.ArchivoAdjuntoRepository;
import com.example.SistemaHistoriasClinicas.Repositories.ConsultaRepository;
import com.example.SistemaHistoriasClinicas.Repositories.PacienteRepository;
import com.example.SistemaHistoriasClinicas.Repositories.ValorDatoLaboratorioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ConsultaService {

    private static final Logger log = LoggerFactory.getLogger(ConsultaService.class);

    private final ConsultaRepository consultaRepository;
    private final PacienteRepository pacienteRepository;
    private final ValorDatoLaboratorioRepository valorDatoLaboratorioRepository;
    private final ArchivoAdjuntoRepository archivoAdjuntoRepository;
    private final AlmacenamientoDeAdjuntos almacenamientoDeAdjuntos;

    public ConsultaService(
            ConsultaRepository consultaRepository,
            PacienteRepository pacienteRepository,
            ValorDatoLaboratorioRepository valorDatoLaboratorioRepository,
            ArchivoAdjuntoRepository archivoAdjuntoRepository,
            AlmacenamientoDeAdjuntos almacenamientoDeAdjuntos) {
        this.consultaRepository = consultaRepository;
        this.pacienteRepository = pacienteRepository;
        this.valorDatoLaboratorioRepository = valorDatoLaboratorioRepository;
        this.archivoAdjuntoRepository = archivoAdjuntoRepository;
        this.almacenamientoDeAdjuntos = almacenamientoDeAdjuntos;
    }

    @Transactional
    public Consulta almacenarNuevaConsulta(Consulta consulta, List<ValorDatoLaboratorio> valoresLaboratorio) {
        return almacenarNuevaConsulta(consulta, valoresLaboratorio, List.of());
    }

    /**
     * Guarda la consulta, sus valores de laboratorio y copias de los archivos
     * adjuntos. Si algo falla no queda nada guardado: se deshace la transacción y
     * se borran las copias ya hechas.
     */
    @Transactional
    public Consulta almacenarNuevaConsulta(
            Consulta consulta,
            List<ValorDatoLaboratorio> valoresLaboratorio,
            List<Path> archivosAdjuntos) {
        Integer pacienteId = consulta.getPaciente().getId();
        Paciente paciente = pacienteRepository.findById(pacienteId).orElse(null);
        if (paciente == null) {
            log.error("No existe el paciente de la consulta. id={}", pacienteId);
            throw new IllegalArgumentException("No existe el paciente de la consulta.");
        }

        validarValoresLaboratorio(valoresLaboratorio);
        validarAdjuntos(archivosAdjuntos);

        consulta.setPaciente(paciente);
        List<String> copiasHechas = new ArrayList<>();
        borrarCopiasSiSeDeshace(copiasHechas);
        try {
            Consulta guardada = consultaRepository.save(consulta);
            if (valoresLaboratorio != null) {
                for (ValorDatoLaboratorio valor : valoresLaboratorio) {
                    valor.setConsulta(guardada);
                    valorDatoLaboratorioRepository.save(valor);
                }
            }
            if (archivosAdjuntos != null) {
                int orden = 1;
                for (Path archivo : archivosAdjuntos) {
                    String rutaRelativa = almacenamientoDeAdjuntos.copiar(archivo, guardada.getId(), orden++);
                    copiasHechas.add(rutaRelativa);
                    archivoAdjuntoRepository.save(new ArchivoAdjunto(
                            guardada,
                            archivo.getFileName().toString(),
                            rutaRelativa
                    ));
                }
            }
            return guardada;
        } catch (RuntimeException e) {
            log.error("No se pudo guardar la consulta", e);
            throw e;
        }
    }

    private void validarValoresLaboratorio(List<ValorDatoLaboratorio> valoresLaboratorio) {
        if (valoresLaboratorio == null) {
            return;
        }
        Set<Integer> datosUsados = new HashSet<>();
        for (ValorDatoLaboratorio valor : valoresLaboratorio) {
            // SQLite no tiene la restricción única (consulta, dato): Hibernate no puede
            // agregarla con ALTER TABLE, así que se valida acá.
            if (valor.getDatoLaboratorio() != null
                    && valor.getDatoLaboratorio().getId() != null
                    && !datosUsados.add(valor.getDatoLaboratorio().getId())) {
                log.error("Dato de laboratorio repetido en la consulta. id={}", valor.getDatoLaboratorio().getId());
                throw new IllegalArgumentException("Un dato de laboratorio se cargó más de una vez en la consulta.");
            }
            if (valor.getId() != null) {
                // Un valor con id ya pertenece a otra consulta: guardarlo lo movería.
                log.error("Se intentó reutilizar un valor de laboratorio ya guardado. id={}", valor.getId());
                throw new IllegalArgumentException("El valor de laboratorio ya pertenece a otra consulta.");
            }
        }
    }

    private void validarAdjuntos(List<Path> archivosAdjuntos) {
        if (archivosAdjuntos == null) {
            return;
        }
        for (Path archivo : archivosAdjuntos) {
            if (!TipoDeArchivo.esPermitido(archivo)) {
                throw new IllegalArgumentException("Tipo de archivo no permitido: " + archivo.getFileName());
            }
            if (!Files.isRegularFile(archivo) || !Files.isReadable(archivo)) {
                throw new IllegalArgumentException("No se puede leer el archivo: " + archivo);
            }
        }
    }

    private void borrarCopiasSiSeDeshace(List<String> copiasHechas) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado != STATUS_COMMITTED) {
                    copiasHechas.forEach(almacenamientoDeAdjuntos::borrar);
                }
            }
        });
    }
}
