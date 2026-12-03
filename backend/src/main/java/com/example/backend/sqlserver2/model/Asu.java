package com.example.backend.sqlserver2.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinColumns;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@IdClass(AsuId.class)
@Table(name = "ASU", schema = "dbo")
public class Asu {

    @Id
    @Column(nullable = false)
    private Integer ENT;

    @Id
    @Column(nullable = false)
    private String AFACOD;

    @Id
    @Column(nullable = false)
    private String ASUCOD;

    @Column(nullable = false)
    private String ASUDES;

    private String ASUECO;

    private Integer MTACOD;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "ENT", referencedColumnName = "ENT", insertable = false, updatable = false),
        @JoinColumn(name = "ASUECO", referencedColumnName = "CONLOT", insertable = false, updatable = false)
    })
    private Conn conn;
    @JsonIgnore
    public Conn getConn() { return conn; }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumns({
        @JoinColumn(name = "ENT", referencedColumnName = "ENT", insertable = false, updatable = false),
        @JoinColumn(name = "MTACOD", referencedColumnName = "MTACOD", insertable = false, updatable = false)
    })
    private Mta mta;
    public Mta getMta() { return mta; }

    public Integer getENT() { return ENT; }
    public void setENT(Integer ENT) { this.ENT = ENT; }

    public String getAFACOD() { return AFACOD; }
    public void setAFACOD(String AFACOD) { this.AFACOD = AFACOD; }

    public String getASUCOD() { return ASUCOD; }
    public void setASUCOD(String ASUCOD) { this.ASUCOD = ASUCOD; }

    public String getASUDES() { return ASUDES; }
    public void setASUDES(String ASUDES) { this.ASUDES = ASUDES; }

    public String getASUECO() { return ASUECO; }
    public void setASUECO(String ASUECO) { this.ASUECO = ASUECO; }

    public Integer getMTACOD() {return MTACOD; }
    public void setMTACOD(Integer MTACOD) { this.MTACOD = MTACOD; }
}
