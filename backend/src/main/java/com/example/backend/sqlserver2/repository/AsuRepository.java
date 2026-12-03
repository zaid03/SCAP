package com.example.backend.sqlserver2.repository;

import java.util.List;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import com.example.backend.dto.magcodOnly;
import com.example.backend.dto.AsuSubfamiliaProjection;
import com.example.backend.sqlserver2.model.Asu;
import com.example.backend.sqlserver2.model.AsuId;
import com.example.backend.dto.ArticuloSubfamilia;
import com.example.backend.dto.AsuSubfamiliaDto;

@Repository
public interface AsuRepository extends JpaRepository<Asu, AsuId>, JpaSpecificationExecutor<Asu> {
    //find an art name to add subs
    List<Asu> findByENTAndAFACODAndASUCOD(int ENT, String AFACOD, String ASUCOD);

    //for deleting familias
    @Modifying
    @Transactional
    int deleteByENTAndAFACOD(Integer ent, String afacod);

    //to delete a subfamilia
    @Modifying
    @Transactional
    int deleteByENTAndAFACODAndASUCOD(Integer ENT, String AFACOD, String ASUCOD);

    //fetching subfamilias and search them and needed to add an articulo for consulta general
    List<Asu> findByENTAndAFACOD(int ent, String afacod);
    List<AsuSubfamiliaProjection> findProjectedByENTAndAFACOD(int ent, String afacod);
    List<Asu> findByENTAndASUCOD(int ent, String asucod);

    //method to fetch articulos to add to proveedor and to find Asu records by ENT and ASUCOD like
    List<ArticuloSubfamilia> findByENTAndAFACODOrENTAndASUCOD(Integer ent, String afacod, Integer ent2, String asucod);
    List<ArticuloSubfamilia> findByENTAndASUDESContaining(int ent, String asudes);
    List<Asu> findAllByENTAndASUDESContaining(int ent, String asudes);

    //needed for deleting an almacenaje
    int countByENTAndMTACOD(Integer ent, Integer mtacod);

    //needed to add an articulo for consulta general
     @Query("""
        SELECT m.MAGCOD AS MAGCOD
        FROM Asu a
        JOIN Mat m
            ON a.ENT = m.ENT
        AND a.MTACOD = m.MTACOD
        WHERE a.ENT = :ent
        AND a.AFACOD = :afacod
        AND a.ASUCOD = :asucod
        """)
    List<magcodOnly> findMagcods(Integer ent, String afacod, String asucod);

    //fetch for subfamilia
    @EntityGraph(attributePaths = "mta")
    List<Asu> findByENT(Integer ent, Pageable pageable);
    @Override
    @EntityGraph(attributePaths = "mta")
    Page<Asu> findAll(Specification<Asu> spec, Pageable pageable);

    //fetching amount of rows for subfamilia
    Integer countByENT(Integer ent);
}