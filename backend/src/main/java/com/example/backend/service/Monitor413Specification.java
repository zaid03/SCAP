package com.example.backend.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Join;

import com.example.backend.sqlserver2.model.Fac;
import com.example.backend.sqlserver2.model.Ter;

public class Monitor413Specification {
    private Monitor413Specification() {}

    public static Specification<Fac> search(
        Integer ent,
        String eje,
        String cge,
        String main_search,
        String fechaTipo,
        LocalDateTime fromDate,
        LocalDateTime toDate
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("ENT"), ent));
            predicates.add(cb.equal(root.get("EJE"), eje));
            predicates.add(cb.equal(root.get("CGECOD"), cge));
            Integer ejercicio = Integer.valueOf(eje);
            predicates.add(cb.lessThan(root.<Integer>get("FACANN"), ejercicio));
            predicates.add(root.get("FACADO").isNull());
            Expression<Double> total = cb.sum(root.<Double>get("FACIEC"), root.<Double>get("FACIDI"));
            Expression<Double> roundedAmount = cb.function("round", Double.class, root.<Double>get("FACIMP"), cb.literal(2));
            Expression<Double> roundedTotal = cb.function("round", Double.class, total, cb.literal(2));
            predicates.add(cb.equal(roundedAmount, roundedTotal));

            Join<Fac, Ter> ter = root.join("ter", JoinType.LEFT);

            if (!isBlank(main_search)) {
                String value = main_search.trim();
                boolean numbersOnly = isNumbersOnly(value);
                if (numbersOnly) {
                    if (value.length() <= 5) {
                        predicates.add(cb.or(
                            cb.equal(root.get("TERCOD"), Integer.parseInt(value)),
                            cb.equal(root.get("FACFAC"), Integer.parseInt(value)),
                            cb.equal(root.get("FACNUM"), Integer.parseInt(value)),
                            cb.equal(cb.upper(root.get("FACDOC")), value.toUpperCase())
                        ));
                    } else {
                        predicates.add(
                            cb.like(cb.upper(ter.get("TERNIF")), "%" + value.toUpperCase() + "%")
                        );
                    }
                } else {
                    if (value.length() > 5) {
                        predicates.add(cb.or(
                            cb.like(cb.upper(ter.get("TERNIF")), "%" + value.toUpperCase() + "%"),
                            cb.like(cb.upper(ter.get("TERNOM")), "%" + value.toUpperCase() + "%"),
                            cb.like(cb.upper(root.get("FACDOC")), "%" + value.toUpperCase() + "%")
                        ));
                    } else {
                        predicates.add(cb.or(
                            cb.like(cb.upper(ter.get("TERNOM")), "%" + value.toUpperCase() + "%"),
                            cb.like(cb.upper(root.get("FACDOC")), "%" + value.toUpperCase() + "%")
                        ));
                    }   
                }
            }

            if (!isBlank(fechaTipo)) {
                if ("registro".equalsIgnoreCase(fechaTipo)) {
                    if (fromDate != null && toDate != null) {
                        predicates.add(
                            cb.between(root.get("FACFRE"), fromDate, toDate)
                        );
                    } else if (fromDate != null) {
                        predicates.add(
                            cb.greaterThanOrEqualTo(root.get("FACFRE"), fromDate)
                        );
                    } else if (toDate != null) {
                        predicates.add(
                            cb.lessThanOrEqualTo(root.get("FACFRE"), toDate)
                        );
                    }    
                }
                if ("factura".equalsIgnoreCase(fechaTipo)) {
                    if (fromDate != null && toDate != null) {
                        predicates.add(
                            cb.between(root.get("FACDAT"), fromDate, toDate)
                        );
                    } else if (fromDate != null) {
                        predicates.add(
                            cb.greaterThanOrEqualTo(root.get("FACDAT"), fromDate)
                        );
                    } else if (toDate != null) {
                        predicates.add(
                            cb.lessThanOrEqualTo(root.get("FACDAT"), toDate)
                        );
                    }    
                }
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean isBlank(String value) {return value == null || value.trim().isEmpty();}
    private static boolean isNumbersOnly(String text) {return text != null && text.matches("\\d+");}
}