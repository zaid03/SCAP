package com.example.backend.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;

import com.example.backend.sqlserver2.model.Asu;

public class subfamiliaConsultaSpecification {
    private subfamiliaConsultaSpecification() {}

    public static Specification<Asu> search(
        Integer ent,
        String searchTerm
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("ENT"), ent));

            if (!isBlank(searchTerm)) {
                String value = searchTerm.trim();
                boolean numbersOnly = isNumbersOnly(value);
                if (numbersOnly) {
                    if (value.length() <= 5) {
                        predicates.add(cb.or(
                            cb.equal(cb.upper(root.get("AFACOD")), value.toUpperCase()),
                            cb.equal(cb.upper(root.get("ASUCOD")), value.toUpperCase())
                        ));
                    } else if (value.length() > 5)  {
                        predicates.add(
                            cb.like(cb.upper(root.get("ASUDES")), "%" + value.toUpperCase() + "%")
                        );
                    }
                } else {
                    predicates.add(
                        cb.like(cb.upper(root.get("ASUDES")), "%" + value.toUpperCase() + "%")
                    );
                }
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean isBlank(String value) {return value == null || value.trim().isEmpty();}
    private static boolean isNumbersOnly(String text) {return text != null && text.matches("\\d+");}
}
