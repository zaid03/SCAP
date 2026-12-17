package com.example.backend.sqlserver2.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.backend.sqlserver2.model.Mma;
import com.example.backend.sqlserver2.model.MmaId;
import com.example.backend.dto.SolicitudesProjection;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface MmaRespository extends JpaRepository<Mma, MmaId> {
    //main fetch for analitica de solicitudes
    List<SolicitudesProjection> findByENTAndMMADHMGreaterThanEqualAndMMADHMLessThanAndMag_MAGCODIsNotNull(
        Integer ent,
        LocalDateTime startInclusive,
        LocalDateTime endExclusive
    );
    default List<SolicitudesProjection> findByEntityAndYearAndMonth(
        Integer ent,
        int year,
        int month
    ) {
        LocalDate firstDayOfMonth = LocalDate.of(year, month, 1);
        return findByENTAndMMADHMGreaterThanEqualAndMMADHMLessThanAndMag_MAGCODIsNotNull(
            ent,
            firstDayOfMonth.atStartOfDay(),
            firstDayOfMonth.plusMonths(1).atStartOfDay()
        );
    }
}