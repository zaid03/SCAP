package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

import com.example.backend.dto.Monitor413Dto;
import com.example.backend.sqlserver2.model.Fac;
import com.example.backend.sqlserver2.model.Ter;
import com.example.backend.sqlserver2.repository.FacRepository;

@ExtendWith(MockitoExtension.class)
class Monitor413SearchTest {

    @Mock
    private FacRepository facRepository;

    @InjectMocks
    private Monitor413Search service;

    @Test
    void search_mapsFacturaAndSupplierAndUsesDefaultPageSettings() {
        LocalDateTime facfco = LocalDateTime.of(2026, 1, 2, 3, 4);
        LocalDateTime facdat = LocalDateTime.of(2026, 1, 3, 4, 5);
        LocalDateTime facfre = LocalDateTime.of(2026, 1, 4, 5, 6);
        Fac factura = factura(facfco, facdat, facfre);
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(List.of(factura), pageables);

        List<Monitor413Dto> result = search(0, 0, null, "asc");

        assertEquals(1, result.size());
        Monitor413Dto row = result.get(0);
        assertEquals(11, row.facnum());
        assertEquals(facfco, row.facfco());
        assertEquals("A", row.facado());
        assertEquals("D", row.factdc());
        assertEquals(2025, row.facann());
        assertEquals(12, row.facfac());
        assertEquals("DOC", row.facdoc());
        assertEquals(13, row.tercod());
        assertEquals(14, row.concod());
        assertEquals(facdat, row.facdat());
        assertEquals("CG", row.cgecod());
        assertEquals("Text", row.factxt());
        assertEquals(facfre, row.facfre());
        assertEquals(100.5, row.facimp());
        assertEquals(40.5, row.faciec());
        assertEquals(60.0, row.facidi());
        assertEquals(1.5, row.facdto());
        assertEquals("TP", row.conctp());
        assertEquals("CP", row.concpr());
        assertEquals("CC", row.conccr());
        assertEquals("PG", row.facfpg());
        assertEquals("OPG", row.facopg());
        assertEquals("TPG", row.factpg());
        assertEquals("Observation", row.facobs());
        assertEquals(15, row.facoct());
        assertEquals("Supplier", row.ter().ternom());
        assertEquals("NIF", row.ter().ternif());

        assertEquals(0, pageables.get(0).getPageNumber());
        assertEquals(20, pageables.get(0).getPageSize());
        assertEquals(Sort.unsorted(), pageables.get(0).getSort());
    }

    @Test
    void search_mapsNullSupplier() {
        Fac factura = new Fac();
        factura.setTer(null);
        stubPageResult(List.of(factura), new ArrayList<>());

        List<Monitor413Dto> result = search(0, 20, null, null);

        assertEquals(1, result.size());
        assertNull(result.get(0).ter());
    }

    @Test
    void search_returnsEmptyWhenPageHasNoContent() {
        stubPageResult(List.of(), new ArrayList<>());

        assertEquals(List.of(), search(0, 20, null, null));
    }

    @Test
    void search_normalizesNegativePageAndInvalidSizeAndBlankSort() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(List.of(), pageables);

        search(-3, -1, "   ", "desc");

        assertEquals(0, pageables.get(0).getPageNumber());
        assertEquals(20, pageables.get(0).getPageSize());
        assertEquals(Sort.unsorted(), pageables.get(0).getSort());
    }

    @Test
    void search_capsPageSizeAt2000() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(List.of(), pageables);

        search(2, 5000, null, "asc");

        assertEquals(2, pageables.get(0).getPageNumber());
        assertEquals(2000, pageables.get(0).getPageSize());
    }

    @Test
    void search_mapsEveryAllowedSortFieldToJpaProperty() {
        Map<String, String> allowedSorts = Map.ofEntries(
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
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(List.of(), pageables);

        for (Map.Entry<String, String> sort : allowedSorts.entrySet()) {
            search(0, 20, sort.getKey(), null);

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
        stubPageResult(List.of(), pageables);

        search(0, 20, "facnum", "DeSc");

        Sort.Order order = pageables.get(0).getSort().getOrderFor("FACNUM");
        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }

    @Test
    void search_ignoresUnsupportedSortField() {
        List<Pageable> pageables = new ArrayList<>();
        stubPageResult(List.of(), pageables);

        search(0, 20, "not-allowed", "desc");

        assertEquals(Sort.unsorted(), pageables.get(0).getSort());
    }

    @Test
    void count_delegatesSpecificationToRepository() {
        when(facRepository.count(ArgumentMatchers.<Specification<Fac>>any()))
            .thenReturn(27L);

        long result = service.countFacturas(
            1, "2026", "C1", "query", "registro",
            LocalDateTime.of(2026, 1, 1, 0, 0),
            LocalDateTime.of(2026, 1, 31, 23, 59)
        );

        assertEquals(27L, result);
        verify(facRepository)
            .count(ArgumentMatchers.<Specification<Fac>>any());
    }

    private List<Monitor413Dto> search(
        int page,
        int size,
        String requestedSort,
        String direction
    ) {
        return service.monitorSearch(
            1, "2026", "C1", null, null, null, null,
            page, size, requestedSort, direction
        );
    }

    private void stubPageResult(List<Fac> content, List<Pageable> capturedPageables) {
        doAnswer(invocation -> {
            capturedPageables.add(invocation.getArgument(1));
            return new PageImpl<>(content);
        }).when(facRepository).findAll(
            ArgumentMatchers.<Specification<Fac>>any(),
            any(Pageable.class)
        );
    }

    private Fac factura(LocalDateTime facfco, LocalDateTime facdat, LocalDateTime facfre) {
        Fac factura = new Fac();
        factura.setFACNUM(11);
        factura.setFACFCO(facfco);
        factura.setFACADO("A");
        factura.setFACTDC("D");
        factura.setFACANN(2025);
        factura.setFACFAC(12);
        factura.setFACDOC("DOC");
        factura.setTERCOD(13);
        factura.setCONCOD(14);
        factura.setFACDAT(facdat);
        factura.setCGECOD("CG");
        factura.setFACTXT("Text");
        factura.setFACFRE(facfre);
        factura.setFACIMP(100.5);
        factura.setFACIEC(40.5);
        factura.setFACIDI(60.0);
        factura.setFACDTO(1.5);
        factura.setCONCTP("TP");
        factura.setCONCPR("CP");
        factura.setCONCCR("CC");
        factura.setFACFPG("PG");
        factura.setFACOPG("OPG");
        factura.setFACTPG("TPG");
        factura.setFACOBS("Observation");
        factura.setFACOCT(15);

        Ter ter = new Ter();
        ter.setTERNOM("Supplier");
        ter.setTERNIF("NIF");
        factura.setTer(ter);
        return factura;
    }
}
