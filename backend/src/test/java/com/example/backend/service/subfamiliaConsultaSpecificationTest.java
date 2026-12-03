package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.jpa.domain.Specification;

import com.example.backend.sqlserver2.model.Asu;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings({ "rawtypes", "unchecked" })
class subfamiliaConsultaSpecificationTest {

    @Mock
    private Root<Asu> root;

    @Mock
    private CriteriaQuery<?> query;

    @Mock
    private CriteriaBuilder cb;

    @Mock
    private Path path;

    @Mock
    private Expression expression;

    @Mock
    private Predicate predicate;

    @BeforeEach
    void setUp() {
        doReturn(path).when(root).get(anyString());
        doReturn(expression).when(cb).upper(any());
        doReturn(predicate).when(cb).equal(any(Expression.class), any(Object.class));
        doReturn(predicate).when(cb).like(any(), anyString());
        doReturn(predicate).when(cb).or(any(Expression.class), any(Expression.class));
        doReturn(predicate).when(cb).and(any(Predicate[].class));
    }

    @Test
    void search_alwaysAddsEntityFilterAndIgnoresBlankTerms() {
        String[] blankTerms = { null, "", " \t " };

        for (String searchTerm : blankTerms) {
            assertSame(predicate, apply(searchTerm));
        }

        verify(root, times(blankTerms.length)).get("ENT");
        verify(cb, times(blankTerms.length)).equal(path, 42);
        verify(cb, times(blankTerms.length)).and(any(Predicate[].class));
        verify(root, never()).get("AFACOD");
        verify(root, never()).get("ASUCOD");
        verify(root, never()).get("ASUDES");
        verify(cb, never()).upper(any());
        verify(cb, never()).like(any(), anyString());
        verify(cb, never()).or(any(Predicate[].class));

        ArgumentCaptor<Predicate[]> predicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(cb, times(blankTerms.length)).and(predicates.capture());
        for (Predicate[] andPredicates : predicates.getAllValues()) {
            assertEquals(1, andPredicates.length);
        }
    }

    @Test
    void search_shortNumericTermMatchesFamilyOrSubfamilyCode() {
        assertSame(predicate, apply(" 00123 "));

        verify(root).get("ENT");
        verify(root).get("AFACOD");
        verify(root).get("ASUCOD");
        verify(root, never()).get("ASUDES");
        verify(cb).equal(path, 42);
        verify(cb, times(2)).upper(path);
        verify(cb, times(2)).equal(expression, "00123");

        verify(cb).or(predicate, predicate);
        ArgumentCaptor<Predicate[]> andPredicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(cb).and(andPredicates.capture());
        assertEquals(2, andPredicates.getValue().length);
    }

    @Test
    void search_longNumericTermMatchesDescription() {
        assertSame(predicate, apply(" 123456 "));

        verify(root).get("ENT");
        verify(root).get("ASUDES");
        verify(root, never()).get("AFACOD");
        verify(root, never()).get("ASUCOD");
        verify(cb).equal(path, 42);
        verify(cb).upper(path);
        verify(cb).like(expression, "%123456%");
        verify(cb, never()).or(any(Predicate[].class));

        ArgumentCaptor<Predicate[]> andPredicates = ArgumentCaptor.forClass(Predicate[].class);
        verify(cb).and(andPredicates.capture());
        assertEquals(2, andPredicates.getValue().length);
    }

    @Test
    void searchTextMatchesUppercasedTrimmedDescription() {
        assertSame(predicate, apply("  aPoSiT  "));

        verify(root).get("ENT");
        verify(root).get("ASUDES");
        verify(root, never()).get("AFACOD");
        verify(root, never()).get("ASUCOD");
        verify(cb).equal(path, 42);
        verify(cb).upper(path);
        verify(cb).like(expression, "%APOSIT%");
        verify(cb, never()).or(any(Predicate[].class));
    }

    private Predicate apply(String searchTerm) {
        Specification<Asu> specification =
            subfamiliaConsultaSpecification.search(42, searchTerm);
        return specification.toPredicate(root, query, cb);
    }
}