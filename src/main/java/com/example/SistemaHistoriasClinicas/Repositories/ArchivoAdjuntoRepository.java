package com.example.SistemaHistoriasClinicas.Repositories;

import com.example.SistemaHistoriasClinicas.Models.ArchivoAdjunto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ArchivoAdjuntoRepository extends JpaRepository<ArchivoAdjunto, Integer> {

    @Query("""
            SELECT adjunto
            FROM ArchivoAdjunto adjunto
            WHERE adjunto.consulta.id = :consultaId
            ORDER BY adjunto.id
            """)
    List<ArchivoAdjunto> findByConsultaId(@Param("consultaId") Integer consultaId);
}
