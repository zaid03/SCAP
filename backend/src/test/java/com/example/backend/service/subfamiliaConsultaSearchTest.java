package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor.SpecificationFluentQuery;

import com.example.backend.dto.SubfamiliaConsultaProjection;
import com.example.backend.dto.subfamiliaConsultaDto;
import com.example.backend.sqlserver2.model.Asu;
import com.example.backend.sqlserver2.repository.AsuRepository;

@ExtendWith(MockitoExtension.class)
class subfamiliaConsultaSearchTest {

    @Mock
    private AsuRepository asuRepository;

    @InjectMocks
    private subfamiliaConsultaSearch service;

    @Test
    void search_mapsAllFieldsAndUsesDefaultPageSettings() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(
            new PageImpl<>(List.of(projection("AF", "S1", "Description", "EC", 4, "Warehouse"))),
            pageables
        );

        List<subfamiliaConsultaDto> result =
            service.searchSubfamiliaConsulta(1, null, 0, 0, null, "asc");

        assertEquals(1, result.size());
        subfamiliaConsultaDto row = result.get(0);
        assertEquals("AF", row.afacod());
        assertEquals("S1", row.asucod());
        assertEquals("Description", row.asudes());
        assertEquals("EC", row.asueco());
        assertEquals(4, row.mtacod());
        assertEquals("Warehouse", row.mta().mtades());

        assertEquals(0, pageables.get(0).getPageNumber());
        assertEquals(20, pageables.get(0).getPageSize());
        assertEquals(Sort.unsorted(), pageables.get(0).getSort());
    }

    @Test
    void search_normalizesNegativePageAndInvalidSizeAndBlankSort() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(new PageImpl<SubfamiliaConsultaProjection>(List.of()), pageables);

        service.searchSubfamiliaConsulta(1, "search", -3, -1, "   ", "desc");

        assertEquals(0, pageables.get(0).getPageNumber());
        assertEquals(20, pageables.get(0).getPageSize());
        assertEquals(Sort.unsorted(), pageables.get(0).getSort());
    }

    @Test
    void search_capsPageSizeAt2000() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(new PageImpl<SubfamiliaConsultaProjection>(List.of()), pageables);

        service.searchSubfamiliaConsulta(1, null, 2, 5000, null, "asc");

        assertEquals(2, pageables.get(0).getPageNumber());
        assertEquals(2000, pageables.get(0).getPageSize());
    }

    @Test
    void search_mapsEveryAllowedSortFieldToJpaProperty() {
        Map<String, String> allowedSorts = Map.of(
            "afacod", "AFACOD",
            "asucod", "ASUCOD",
            "asudes", "ASUDES",
            "asueco", "ASUECO",
            "mtacod", "MTACOD",
            "mta.mtades", "mta.MTADES"
        );
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(new PageImpl<SubfamiliaConsultaProjection>(List.of()), pageables);

        for (Map.Entry<String, String> sort : allowedSorts.entrySet()) {
            service.searchSubfamiliaConsulta(1, null, 0, 20, sort.getKey(), null);

            Sort.Order order = pageables.get(pageables.size() - 1)
                .getSort()
                .getOrderFor(sort.getValue());
            assertNotNull(order, sort.getKey());
            assertEquals(Sort.Direction.ASC, order.getDirection(), sort.getKey());
        }
    }

    @Test
    void search_usesDescendingSortCaseInsensitively() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(new PageImpl<SubfamiliaConsultaProjection>(List.of()), pageables);

        service.searchSubfamiliaConsulta(1, null, 0, 20, "asucod", "DeSc");

        Sort.Order order = pageables.get(0).getSort().getOrderFor("ASUCOD");
        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }

    @Test
    void search_ignoresUnsupportedSortField() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(new PageImpl<SubfamiliaConsultaProjection>(List.of()), pageables);

        service.searchSubfamiliaConsulta(1, null, 0, 20, "not-allowed", "desc");

        assertEquals(Sort.unsorted(), pageables.get(0).getSort());
    }

    @Test
    void search_mapsNullMta() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(
            new PageImpl<>(List.of(projection("AF", "S1", "Description", "EC", 4, null))),
            pageables
        );

        List<subfamiliaConsultaDto> result =
            service.searchSubfamiliaConsulta(1, "term", 0, 20, null, "asc");

        assertEquals(1, result.size());
        assertNull(result.get(0).mta());
    }

    @Test
    void search_returnsEmptyWhenPageHasNoContent() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(new PageImpl<SubfamiliaConsultaProjection>(List.of()), pageables);

        assertEquals(
            List.of(),
            service.searchSubfamiliaConsulta(1, "term", 0, 20, null, "asc")
        );
    }

    @Test
    void count_usesEntityCountForNullAndBlankTerms() {
        when(asuRepository.countByENT(1)).thenReturn(25);

        assertEquals(25L, service.countAlbaranConsulta(1, null));
        assertEquals(25L, service.countAlbaranConsulta(1, ""));
        assertEquals(25L, service.countAlbaranConsulta(1, " \t "));

        verify(asuRepository, times(3)).countByENT(1);
        verify(asuRepository, never()).count(ArgumentMatchers.<Specification<Asu>>any());
    }

    @Test
    void count_usesSpecificationForNonBlankTerm() {
        when(asuRepository.count(ArgumentMatchers.<Specification<Asu>>any())).thenReturn(7L);

        assertEquals(7L, service.countAlbaranConsulta(1, " search "));

        verify(asuRepository).count(ArgumentMatchers.<Specification<Asu>>any());
        verify(asuRepository, never()).countByENT(anyInt());
    }

    private SubfamiliaConsultaProjection projection(
        String afacod,
        String asucod,
        String asudes,
        String asueco,
        Integer mtacod,
        String mtades
    ) {
        return new SubfamiliaConsultaProjection() {
            @Override
            public String getAFACOD() { return afacod; }
            @Override
            public String getASUCOD() { return asucod; }
            @Override
            public String getASUDES() { return asudes; }
            @Override
            public String getASUECO() { return asueco; }
            @Override
            public Integer getMTACOD() { return mtacod; }
            @Override
            public MtaProjection getMta() {
                return mtades == null ? null : () -> mtades;
            }
        };
    }

    private void stubPageResult(
        Page<SubfamiliaConsultaProjection> result,
        List<Pageable> capturedPageables
    ) {
        doAnswer(invocation -> {
            Function<SpecificationFluentQuery<Asu>, Page<SubfamiliaConsultaProjection>> queryFunction =
                invocation.getArgument(1);
            SpecificationFluentQuery<Asu> query = mockSpecificationFluentQuery();
            SpecificationFluentQuery<SubfamiliaConsultaProjection> projectionQuery =
                mockSpecificationFluentQuery();

            when(query.as(SubfamiliaConsultaProjection.class)).thenReturn(projectionQuery);
            when(projectionQuery.page(any(Pageable.class))).thenAnswer(pageInvocation -> {
                capturedPageables.add(pageInvocation.getArgument(0));
                return result;
            });

            return queryFunction.apply(query);
        }).when(asuRepository).<Asu, Page<SubfamiliaConsultaProjection>>findBy(
            ArgumentMatchers.<Specification<Asu>>any(),
            ArgumentMatchers.<Function<SpecificationFluentQuery<Asu>, Page<SubfamiliaConsultaProjection>>>any()
        );
    }

    @SuppressWarnings("unchecked")
    private <T> SpecificationFluentQuery<T> mockSpecificationFluentQuery() {
        return (SpecificationFluentQuery<T>) mock(SpecificationFluentQuery.class);
    }
}