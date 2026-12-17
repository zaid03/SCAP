package com.example.backend.sqlserver2.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@IdClass(MagId.class)
@Table(name = "MAG", schema = "dbo")
public class MagForMma {
    @Id
    private Integer ENT;

    @Id
    private Integer MAGCOD;

    private String DEPCOD;

    public Integer getENT() { return ENT; }
    public void setENT(Integer ENT) { this.ENT = ENT; }

    public Integer getMAGCOD() { return MAGCOD; }
    public void setMAGCOD(Integer MAGCOD) { this.MAGCOD = MAGCOD; }

    public String getDEPCOD() { return DEPCOD; }
    public void setDEPCOD(String DEPCOD) { this.DEPCOD = DEPCOD; }
}