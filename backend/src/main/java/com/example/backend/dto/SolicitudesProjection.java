package com.example.backend.dto;

public interface SolicitudesProjection {
    Integer getMMANUM();
    String getDEPCOD();
    String getARTCOD();
    Double getMMAUNI();
    Double getMMAPRE();
    MagProjection getMag();

    interface MagProjection {
        String getDEPCOD();
    }
}