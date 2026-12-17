package com.example.backend.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.backend.sqlserver2.repository.MmaRespository;
import com.example.backend.dto.SolicitudesProjection;

@RestController
@RequestMapping("/api/mma")
public class MmaController {
    @Autowired
    private MmaRespository mmaRespository;

    private static final String SIN_RESULTADO = "Sin resultado";
    private static final String ERROR = "Error :";

    //main fetch for analitica de solicitudes
    @GetMapping("/solicitudes-all/{ent}/{year}/{month}")
    public ResponseEntity<?> fetchSolicitudes(
        @PathVariable Integer ent,
        @PathVariable Integer year,
        @PathVariable Integer month
    ) {
        try {
            List<SolicitudesProjection> solicitudes = mmaRespository.findByEntityAndYearAndMonth(ent, year, month);

            if (solicitudes.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            return ResponseEntity.ok(solicitudes);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }
}