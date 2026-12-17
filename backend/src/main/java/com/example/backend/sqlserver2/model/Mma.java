package com.example.backend.sqlserver2.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@IdClass(MmaId.class)
@Table(name = "MMA", schema = "dbo")
public class Mma {
    @Id
    private Integer ENT;

    @Id
    private Integer MMATIP;

    @Id
    private Integer MMANUM;

    @Id
    private Integer MMASUB;

    @Id
    private Integer MMAESI;

    @Id
    private String AFACOD;

    @Id
    private String ASUCOD;

    @Id
    private String ARTCOD;

    @Id
    private Integer MMANEN;

    private Integer MAGCOD;

    private LocalDateTime MMADAT;

    private Double MMAUNI;

    private Double MMAPRE;

    private String DEPCOD;

    private Integer SOLENT;

    private Double MMASTO;

    private Double MMAPMP;

    private LocalDateTime MMADHM;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "ENT", referencedColumnName = "ENT", insertable = false, updatable = false),
        @JoinColumn(name = "MAGCOD", referencedColumnName = "MAGCOD", insertable = false, updatable = false)

    })
    public MagForMma mag;
    public MagForMma getMag() {return mag;}

    public Integer getENT() {return ENT;}
    public void setENT(Integer ENT) {this.ENT = ENT;}

    public Integer getMMATIP() {return MMATIP;}
    public void setMMATIP(Integer MMATIP) {this.MMATIP = MMATIP;}

    public Integer getMMANUM() {return MMANUM;}
    public void setMMANUM(Integer MMANUM) {this.MMANUM = MMANUM;}

    public Integer getMMASUB() {return MMASUB;}
    public void setMMASUB(Integer MMASUB) {this.MMASUB = MMASUB;}

    public Integer getMMAESI() {return MMAESI;}
    public void setMMAESI(Integer MMAESI) {this.MMAESI = MMAESI;}

    public String getAFACOD() {return AFACOD;}
    public void setAFACOD(String AFACOD) {this.AFACOD = AFACOD;}

    public String getASUCOD() {return ASUCOD;}
    public void setASUCOD(String ASUCOD) {this.ASUCOD = ASUCOD;}

    public String getARTCOD() {return ARTCOD;}
    public void setARTCOD(String ARTCOD) {this.ARTCOD = ARTCOD;}

    public Integer getMMANEN() {return MMANEN;}
    public void setMMANEN(Integer MMANEN) {this.MMANEN = MMANEN;}

    public Integer getMAGCOD() {return MAGCOD;}
    public void setMAGCOD(Integer MAGCOD) {this.MAGCOD = MAGCOD;}

    public LocalDateTime getMMADAT() {return MMADAT;}
    public void setMMADAT(LocalDateTime MMADAT) {this.MMADAT = MMADAT;}

    public Double getMMAUNI() {return MMAUNI;}
    public void setMMAUNI(Double MMAUNI) {this.MMAUNI = MMAUNI;}

    public Double getMMAPRE() {return MMAPRE;}
    public void setMMAPRE(Double MMAPRE) {this.MMAPRE = MMAPRE;}

    public String getDEPCOD() {return DEPCOD;}
    public void setDEPCOD(String DEPCOD) {this.DEPCOD = DEPCOD;}

    public Integer getSOLENT() {return SOLENT;}
    public void setSOLENT(Integer SOLENT) {this.SOLENT = SOLENT;}

    public Double getMMASTO() {return MMASTO;}
    public void setMMASTO(Double MMASTO) {this.MMASTO = MMASTO;}

    public Double getMMAPMP() {return MMAPMP;}
    public void setMMAPMP(Double MMAPMP) {this.MMAPMP = MMAPMP;}

    public LocalDateTime getMMADHM() {return MMADHM;}
    public void setMMADHM(LocalDateTime MMADHM) {this.MMADHM = MMADHM;}
}