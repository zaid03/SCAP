package com.example.backend.dto;

import java.time.LocalDateTime;

public record Monitor413Dto(
    Integer facnum, 
    LocalDateTime facfco,
    String facado, 
    String factdc, 
    Integer facann, 
    Integer facfac, 
    String facdoc,
    Integer tercod,
    Integer concod, 
    LocalDateTime facdat, 
    String cgecod,
    String factxt, 
    LocalDateTime facfre,
    Double facimp, 
    Double faciec,
    Double facidi, 
    Double facdto, 
    String conctp, 
    String concpr, 
    String conccr,
    String facfpg,
    String facopg,
    String factpg,
    String facobs,
    Integer facoct,
    TerDto ter
) {
    public record TerDto(
        String ternom,
        String ternif
    ) {}
}