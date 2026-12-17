package com.example.backend.sqlserver2.model;

import java.io.Serializable;
import java.util.Objects;

public class MmaId implements Serializable {
    private Integer ENT;
    private Integer MMATIP;
    private Integer MMANUM;
    private Integer MMASUB;
    private Integer MMAESI;
    private String AFACOD;
    private String ASUCOD;
    private String ARTCOD;
    private Integer MMANEN;

    public MmaId() {}
    public MmaId(Integer ENT, Integer MMATIP, Integer MMANUM, Integer MMASUB, Integer MMAESI, String AFACOD, String ASUCOD, String ARTCOD, Integer MMANEN) {
        this.ENT = ENT;
        this.MMATIP = MMATIP;
        this.MMANUM = MMANUM;
        this.MMASUB = MMASUB;
        this.MMAESI = MMAESI;
        this.AFACOD = AFACOD;
        this.ASUCOD = ASUCOD;
        this.ARTCOD = ARTCOD;
        this.MMANEN = MMANEN;
    }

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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MmaId mmaId = (MmaId) o;
        return Objects.equals(ENT, mmaId.ENT) &&
            Objects.equals(MMATIP, mmaId.MMATIP) &&
            Objects.equals(MMANUM, mmaId.MMANUM) &&
            Objects.equals(MMASUB, mmaId.MMASUB) &&
            Objects.equals(MMAESI, mmaId.MMAESI) &&
            Objects.equals(AFACOD, mmaId.AFACOD) &&
            Objects.equals(ASUCOD, mmaId.ASUCOD) &&
            Objects.equals(ARTCOD, mmaId.ARTCOD) &&
            Objects.equals(MMANEN, mmaId.MMANEN);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ENT, MMATIP, MMANUM, MMASUB, MMAESI, AFACOD, ASUCOD, ARTCOD, MMANEN);
    }
}