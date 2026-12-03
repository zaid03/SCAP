package com.example.backend.dto;

public record subfamiliaConsultaDto(
    String afacod,
    String asucod,
    String asudes,
    String asueco,
    Integer mtacod,
    MtaDto mta
) {
    public record MtaDto(
        String mtades
    ) {}
}