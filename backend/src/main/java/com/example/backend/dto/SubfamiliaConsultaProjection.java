package com.example.backend.dto;

public interface SubfamiliaConsultaProjection {
    String getAFACOD();
    String getASUCOD();
    String getASUDES();
    String getASUECO();
    Integer getMTACOD();
    MtaProjection getMta();

    interface MtaProjection {
        String getMTADES();
    }
}