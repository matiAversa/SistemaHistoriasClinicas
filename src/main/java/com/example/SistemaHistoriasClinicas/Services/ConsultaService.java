package com.example.SistemaHistoriasClinicas.Services;

import com.example.SistemaHistoriasClinicas.Models.Consulta;
import com.example.SistemaHistoriasClinicas.Models.Paciente;
import com.example.SistemaHistoriasClinicas.Models.ValorDatoLaboratorio;
import com.example.SistemaHistoriasClinicas.Repositories.ConsultaRepository;
import com.example.SistemaHistoriasClinicas.Repositories.PacienteRepository;
import com.example.SistemaHistoriasClinicas.Repositories.ValorDatoLaboratorioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ConsultaService {

    private static final Logger log = LoggerFactory.getLogger(ConsultaService.class);

    private final ConsultaRepository consultaRepository;
    private final PacienteRepository pacienteRepository;
    private final ValorDatoLaboratorioRepository valorDatoLaboratorioRepository;

    public ConsultaService(
            ConsultaRepository consultaRepository,
            PacienteRepository pacienteRepository,
            ValorDatoLaboratorioRepository valorDatoLaboratorioRepository) {
        this.consultaRepository = consultaRepository;
        this.pacienteRepository = pacienteRepository;
        this.valorDatoLaboratorioRepository = valorDatoLaboratorioRepository;
    }

    @Transactional
    public Consulta almacenarNuevaConsulta(Consulta consulta, List<ValorDatoLaboratorio> valoresLaboratorio) {
        Integer pacienteId = consulta.getPaciente().getId();
        Paciente paciente = pacienteRepository.findById(pacienteId).orElse(null);
        if (paciente == null) {
            log.error("No existe el paciente de la consulta. id={}", pacienteId);
            throw new IllegalArgumentException("No existe el paciente de la consulta.");
        }

        if (valoresLaboratorio != null) {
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

        consulta.setPaciente(paciente);
        try {
            Consulta guardada = consultaRepository.save(consulta);
            if (valoresLaboratorio != null) {
                for (ValorDatoLaboratorio valor : valoresLaboratorio) {
                    valor.setConsulta(guardada);
                    valorDatoLaboratorioRepository.save(valor);
                }
            }
            return guardada;
        } catch (RuntimeException e) {
            log.error("No se pudo guardar la consulta", e);
            throw e;
        }
    }
}
