package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.jpa.domain.Specification;

import com.example.backend.sqlserver2.model.Fac;
import com.example.backend.sqlserver2.model.Ter;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings({ "rawtypes", "unchecked" })
class Monitor413SpecificationTest {

    @Mock
    private Root<Fac> root;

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

    @Mock
    private Join<Fac, Ter> terJoin;

    @BeforeEach
    void setUp() {
        doReturn(path).when(root).get(anyString());
        doReturn(path).when(terJoin).get(anyString());
        doReturn(terJoin).when(root).join("ter", JoinType.LEFT);
        doReturn(predicate).when(path).isNull();
        doReturn(expression).when(cb).upper(any());
        doReturn(expression).when(cb).sum(any(Expression.class), any(Expression.class));
        doReturn(expression).when(cb).function(
            anyString(),
            eq(Double.class),
            any(Expression[].class)
        );
        doReturn(expression).when(cb).literal(2);
        doReturn(predicate).when(cb).equal(any(Expression.class), any(Object.class));
        doReturn(predicate).when(cb).equal(any(Expression.class), any(Expression.class));
        doReturn(predicate).when(cb).lessThan(any(Expression.class), any(Comparable.class));
        doReturn(predicate).when(cb).like(any(Expression.class), anyString());
        doReturn(predicate).when(cb).or(any(Predicate[].class));
        doReturn(predicate).when(cb).and(any(Predicate[].class));
        doReturn(predicate).when(cb).between(
            any(Expression.class),
            any(Comparable.class),
            any(Comparable.class)
        );
        doReturn(predicate).when(cb).greaterThanOrEqualTo(
            any(Expression.class),
            any(Comparable.class)
        );
        doReturn(predicate).when(cb).lessThanOrEqualTo(
            any(Expression.class),
            any(Comparable.class)
        );
    }

    @Test
    void search_appliesRequiredEligibilityAndRoundedAmountPredicates() {
        assertSame(apply(null, null, null, null), predicate);

        verify(root).get("ENT");
        verify(root).get("EJE");
        verify(root).get("CGECOD");
        verify(root).get("FACANN");
        verify(root).get("FACADO");
        verify(root).get("FACIMP");
        verify(root).get("FACIEC");
        verify(root).get("FACIDI");
        verify(cb).lessThan(path, 2026);
        verify(path).isNull();
        verify(cb).sum(path, path);
        verify(cb, times(2)).function(eq("round"), eq(Double.class), any(Expression[].class));
        verify(cb).equal(expression, expression);
        verify(root).join("ter", JoinType.LEFT);
        verify(cb).and(any(Predicate[].class));
    }

    @Test
    void search_ignoresNullAndBlankMainSearch() {
        apply(null, null, null, null);
        apply(" \t ", null, null, null);

        verify(root, never()).get("TERCOD");
        verify(root, never()).get("FACFAC");
        verify(root, never()).get("FACNUM");
        verify(root, never()).get("FACDOC");
        verify(terJoin, never()).get("TERNIF");
        verify(terJoin, never()).get("TERNOM");
    }

    @Test
    void search_shortNumericTermChecksFacturaNumbersAndCode() {
        apply(" 00123 ", null, null, null);

        verify(root).get("TERCOD");
        verify(root).get("FACFAC");
        verify(root).get("FACNUM");
        verify(root).get("FACDOC");
        verify(cb, times(3)).equal(path, 123);
        verify(cb).equal(expression, "00123");
        verify(cb).or(predicate, predicate, predicate, predicate);
        verify(terJoin, never()).get("TERNIF");
        verify(terJoin, never()).get("TERNOM");
    }

    @Test
    void search_longNumericTermMatchesSupplierNif() {
        apply(" 123456 ", null, null, null);

        verify(terJoin).get("TERNIF");
        verify(cb).like(expression, "%123456%");
        verify(root, never()).get("FACDOC");
        verify(terJoin, never()).get("TERNOM");
    }

    @Test
    void search_shortTextMatchesSupplierNameAndInvoiceDocument() {
        apply(" abcd ", null, null, null);

        verify(terJoin).get("TERNOM");
        verify(root).get("FACDOC");
        verify(cb, times(2)).like(expression, "%ABCD%");
        verify(terJoin, never()).get("TERNIF");
        verify(cb).or(predicate, predicate);
    }

    @Test
    void search_longTextMatchesSupplierNifNameAndInvoiceDocument() {
        apply(" proveedor largo ", null, null, null);

        verify(terJoin).get("TERNIF");
        verify(terJoin).get("TERNOM");
        verify(root).get("FACDOC");
        verify(cb, times(3)).like(expression, "%PROVEEDOR LARGO%");
        verify(cb).or(predicate, predicate, predicate);
    }

    @Test
    void search_registrationDateSupportsRangeAndSingleBounds() {
        LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 1, 31, 23, 59);

        apply(null, "registro", from, to);
        verify(root).get("FACFRE");
        verify(cb).between(path, from, to);

        apply(null, "REGISTRO", from, null);
        verify(cb).greaterThanOrEqualTo(path, from);

        apply(null, "registro", null, to);
        verify(cb).lessThanOrEqualTo(path, to);
    }

    @Test
    void search_invoiceDateSupportsRangeAndSingleBounds() {
        LocalDateTime from = LocalDateTime.of(2026, 2, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 2, 28, 23, 59);

        apply(null, "factura", from, to);
        verify(root).get("FACDAT");
        verify(cb).between(path, from, to);

        apply(null, "factura", from, null);
        verify(cb).greaterThanOrEqualTo(path, from);

        apply(null, "factura", null, to);
        verify(cb).lessThanOrEqualTo(path, to);
    }

    @Test
    void search_ignoresUnknownDateTypeAndNoDateBounds() {
        apply(null, null, null, null);
        apply(null, "unknown", LocalDateTime.now(), LocalDateTime.now());
        apply(null, "registro", null, null);
        apply(null, "factura", null, null);

        verify(root, never()).get("FACFRE");
        verify(root, never()).get("FACDAT");
        verify(cb, never()).between(
            any(Expression.class),
            any(Comparable.class),
            any(Comparable.class)
        );
        verify(cb, never()).greaterThanOrEqualTo(any(Expression.class), any(Comparable.class));
        verify(cb, never()).lessThanOrEqualTo(any(Expression.class), any(Comparable.class));
    }

    private Predicate apply(
        String mainSearch,
        String dateType,
        LocalDateTime from,
        LocalDateTime to
    ) {
        Specification<Fac> specification = Monitor413Specification.search(
            1, "2026", "C1", mainSearch, dateType, from, to
        );
        return specification.toPredicate(root, query, cb);
    }
}
