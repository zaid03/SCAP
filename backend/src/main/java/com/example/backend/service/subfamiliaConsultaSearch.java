package com.example.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;

import com.example.backend.sqlserver2.model.Asu;
import com.example.backend.sqlserver2.repository.AsuRepository;
import com.example.backend.dto.SubfamiliaConsultaProjection;
import com.example.backend.dto.subfamiliaConsultaDto;
import com.example.backend.dto.subfamiliaConsultaDto.MtaDto;

import java.util.List;
import java.util.Map;

@Service
public class subfamiliaConsultaSearch {
    @Autowired
    private AsuRepository asuRepository;

    private static final int PAGE_SIZE = 20;

    private static final Map<String, String> ALLOWED_SORTS = Map.ofEntries(
        Map.entry("afacod", "AFACOD"),
        Map.entry("asucod", "ASUCOD"),
        Map.entry("asudes", "ASUDES"),
        Map.entry("asueco", "ASUECO"),
        Map.entry("mtacod", "MTACOD"),
        Map.entry("mta.mtades", "mta.MTADES")
    );

    private subfamiliaConsultaDto toDto(SubfamiliaConsultaProjection row) {
        return new subfamiliaConsultaDto(
            row.getAFACOD(),
            row.getASUCOD(),
            row.getASUDES(),
            row.getASUECO(),
            row.getMTACOD(),
            row.getMta() == null
                ? null
                : new MtaDto(row.getMta().getMTADES())
        );
    }

    public List<subfamiliaConsultaDto> searchSubfamiliaConsulta(
        Integer ent,
        String searchTerm,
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

        Specification<Asu> specification = subfamiliaConsultaSpecification.search(ent, searchTerm);
        Pageable searchPageable = pageable;

        Page<SubfamiliaConsultaProjection> result = asuRepository.findBy(
            specification,
            query -> query.as(SubfamiliaConsultaProjection.class).page(searchPageable)
        );

        return result.getContent().stream().map(this::toDto).toList();

    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public long countAlbaranConsulta(
        Integer ent,
        String searchTerm
    ) {
        boolean noFilter = isBlank(searchTerm);

        if (noFilter) {
            return asuRepository.countByENT(ent);
        }

        Specification<Asu> specification = subfamiliaConsultaSpecification.search(ent, searchTerm);
        return asuRepository.count(specification);
    }
}