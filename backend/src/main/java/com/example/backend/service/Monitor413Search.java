package com.example.backend.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;

import com.example.backend.dto.Monitor413Dto;
import com.example.backend.dto.Monitor413Dto.TerDto;
import com.example.backend.sqlserver2.model.Fac;
import com.example.backend.sqlserver2.repository.FacRepository;

@Service
public class Monitor413Search {
    @Autowired
    private FacRepository facRepository;

    private static final int PAGE_SIZE = 20;

    private static final Map<String, String> ALLOWED_SORTS = Map.ofEntries(
        Map.entry("facnum", "FACNUM"),
        Map.entry("facfco", "FACFCO"),
        Map.entry("facado", "FACADO"),
        Map.entry("facann", "FACANN"),
        Map.entry("facfac", "FACFAC"),
        Map.entry("facdoc", "FACDOC"),
        Map.entry("tercod", "TERCOD"),
        Map.entry("concod", "CONCOD"),
        Map.entry("facdat", "FACDAT"),
        Map.entry("factxt", "FACTXT"),
        Map.entry("facfre", "FACFRE"),
        Map.entry("facimp", "FACIMP"),
        Map.entry("facdto", "FACDTO"),
        Map.entry("ter_ternom", "ter_TERNOM"),
        Map.entry("ter_ternif", "ter_TERNIF")
    );

    private Monitor413Dto toDto(Fac fac) {
        return new Monitor413Dto(
            fac.getFACNUM(),
            fac.getFACFCO(),
            fac.getFACADO(),
            fac.getFACTDC(),
            fac.getFACANN(),
            fac.getFACFAC(),
            fac.getFACDOC(),
            fac.getTERCOD(),
            fac.getCONCOD(),
            fac.getFACDAT(),
            fac.getCGECOD(),
            fac.getFACTXT(),
            fac.getFACFRE(),
            fac.getFACIMP(),
            fac.getFACIEC(),
            fac.getFACIDI(),
            fac.getFACDTO(),
            fac.getCONCTP(),
            fac.getCONCPR(),
            fac.getCONCCR(),
            fac.getFACFPG(),
            fac.getFACOPG(),
            fac.getFACTPG(),
            fac.getFACOBS(),
            fac.getFACOCT(),
            fac.getTer() == null ? null : new TerDto(
                fac.getTer().getTERNOM(),
                fac.getTer().getTERNIF()
            )
        );
    }

    public List<Monitor413Dto> monitorSearch(
        Integer ent,
        String eje,
        String cge,
        String main_search,
        String fechaTipo,
        LocalDateTime fromDate,
        LocalDateTime toDate,
        int page,
        int size,
        String sort,
        String direction
    ) {
        int safeSize = size > 0 ? Math.min(size, 2000) : PAGE_SIZE;
        int safePage = Math.max(page, 0);

        Pageable pageable = PageRequest.of(
            safePage,
            safeSize,
            Sort.unsorted()
        );

        if (!isBlank(sort)) {
            String property = ALLOWED_SORTS.get(sort);

            if (property != null) {
                Sort.Direction sortDirection =
                    "desc".equalsIgnoreCase(direction)
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC;

                pageable = PageRequest.of(
                    safePage,
                    safeSize,
                    Sort.by(sortDirection, property)
                );
            }
        }

        Specification<Fac> specification = Monitor413Specification.search(ent, eje, cge, main_search, fechaTipo, fromDate, toDate);
        Pageable searchPageable = pageable;

        Page<Fac> facturas = facRepository.findAll(specification, searchPageable);

        return  facturas.getContent().stream().map(this::toDto).toList();
    }

    private boolean isBlank(String value) {return value == null || value.trim().isEmpty();}

    public long countFacturas(
        Integer ent,
        String eje,
        String cge,
        String main_search,
        String fechaTipo,
        LocalDateTime fromDate,
        LocalDateTime toDate
    ) {
        Specification<Fac> specification = Monitor413Specification.search(ent, eje, cge, main_search, fechaTipo, fromDate, toDate);
        return facRepository.count(specification);
    }
}