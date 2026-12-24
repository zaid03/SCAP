package com.example.backend.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import com.example.backend.sqlserver2.model.Fac;

public class TranspasoFacturasSpecification {
    private TranspasoFacturasSpecification() {}

    public static Specification<Fac> searchTranspaso(
        Integer ent,
        String eje,
        String cgecod,
        String main_search,
        String fechaType,
        LocalDateTime desde,
        LocalDateTime hasta
    ) {
        return (root, query, cb) -> {
            if (query.getResultType() == Fac.class) {
                root.fetch("ter", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("ENT"), ent));
            predicates.add(cb.equal(root.get("EJE"), eje));
            predicates.add(cb.equal(root.get("CGECOD"), cgecod));
            predicates.add(cb.lessThan(root.<Integer>get("FACANN"), Integer.valueOf(eje)));
            predicates.add(cb.isNull(root.get("FACADO")));

            if (!isBlank(main_search)) {
                String value = main_search.trim();
                boolean numbersOnly = isNumbersOnly(value);
                boolean hasLetters = value.chars().anyMatch(Character::isLetter);
                int length = value.length();
                if (numbersOnly) {
                    if (value.length() <= 5) {
                        Integer numericValue = Integer.valueOf(value);
                        predicates.add(cb.or(
                            cb.equal(root.get("TERCOD"), numericValue),
                            cb.equal(root.get("FACFAC"), numericValue),
                            cb.equal(root.get("FACNUM"), numericValue),
                            cb.equal(root.get("FACDOC"), value)
                        ));
                    } else if (value.length() > 5)  {
                        predicates.add(cb.like(
                            cb.upper(root.get("ter").get("TERNIF")),
                            "%" + value.toUpperCase() + "%"
                        ));
                    }
                } else if (hasLetters && length > 5) {
                    predicates.add(cb.or(
                        cb.like(cb.upper(root.get("ter").get("TERNIF")), "%" + value.toUpperCase() + "%"),
                        cb.like(cb.upper(root.get("ter").get("TERNOM")), "%" + value.toUpperCase() + "%"),
                        cb.like(cb.upper(root.get("FACDOC")), "%" + value.toUpperCase() + "%")
                    ));
                } else {
                    predicates.add(cb.or(
                        cb.like(cb.upper(root.get("ter").get("TERNOM")), "%" + value.toUpperCase() + "%"),
                        cb.like(cb.upper(root.get("FACDOC")), "%" + value.toUpperCase() + "%")
                    ));
                }
            }

            if (!isBlank(fechaType)) {
                if (desde != null) {
                    if ("factura".equalsIgnoreCase(fechaType)) {
                        predicates.add(cb.greaterThanOrEqualTo(root.get("FACDAT"), desde));
                    } else {
                        predicates.add(cb.greaterThanOrEqualTo(root.get("FACFRE"), desde));
                    }
                }
                
                if (hasta != null) {
                    if ("factura".equalsIgnoreCase(fechaType)) {
                        predicates.add(cb.lessThanOrEqualTo(root.get("FACDAT"), hasta));
                    } else {
                        predicates.add(cb.lessThanOrEqualTo(root.get("FACFRE"), hasta));
                    }
                }
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
    private static boolean isBlank(String value) {return value == null || value.trim().isEmpty();}
    private static boolean isNumbersOnly(String text) {return text != null && text.matches("\\d+");}
}