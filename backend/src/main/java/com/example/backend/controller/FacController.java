package com.example.backend.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.backend.dto.Monitor413Dto;
import com.example.backend.dto.CuentaBancaria;
import com.example.backend.dto.FacWithTerProjection;
import com.example.backend.dto.FacturaInsertDto;
import com.example.backend.dto.Tercero;
import com.example.backend.exception.XmlParsingException;
import com.example.backend.service.FacContabilizacionSpecification;
import com.example.backend.service.FacturaInsertService;
import com.example.backend.service.FacturaSearch;
import com.example.backend.service.SicalService;
import com.example.backend.service.Monitor413Search;
import com.example.backend.service.TranspasoFacturasSpecification;
import com.example.backend.sqlserver2.model.Fac;
import com.example.backend.sqlserver2.model.FacId;
import com.example.backend.sqlserver2.model.Ter;
import com.example.backend.sqlserver2.model.TerId;
import com.example.backend.sqlserver2.repository.FacRepository;
import com.example.backend.sqlserver2.repository.FdeRepository;
import com.example.backend.sqlserver2.repository.FdtRepository;
import com.example.backend.sqlserver2.repository.TerRepository;

@RestController
@RequestMapping("/api/fac")
public class FacController {
    @Autowired
    private FacRepository facRepository;
    @Autowired
    private FacturaInsertService facturaInsertService;
    @Autowired
    private FdeRepository fdeRepository;
    @Autowired
    private FdtRepository fdtRepository;
    @Autowired
    private FacturaSearch facturaSearch;
    @Autowired
    private SicalService sicalService;
    @Autowired
    private TerRepository terRepository;
    @Autowired
    private Monitor413Search monitor413Search;

    private static final String SIN_RESULTADO = "Sin resultado";
    private static final String ERROR = "Error :";

    //for the main list
    @GetMapping("/{ent}/{eje}/{cgecod}")
    public ResponseEntity<?> getFacturas(
        @PathVariable Integer ent,
        @PathVariable String eje,
        @PathVariable String cgecod
    ) {
        try {
            List<FacWithTerProjection> facturas = facRepository.findByENTAndEJEAndCGECODOrderByFACFREAsc(ent, eje, cgecod);
            if (facturas.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }
            
            return ResponseEntity.ok(facturas);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //same but for gestion
    @GetMapping("/noCont/{ent}/{eje}/{cgecod}")
    public ResponseEntity<?> getFacturasNoCont(
        @PathVariable Integer ent,
        @PathVariable String eje,
        @PathVariable String cgecod
    ) {
        try {
            List<FacWithTerProjection> facturas = facRepository.findByENTAndEJEAndCGECODAndFACADOIsNullOrderByFACFREAsc(ent, eje, cgecod);
            if (facturas.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }
            
            return ResponseEntity.ok(facturas);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //search in gestion de factura
    @GetMapping("/search-factura")
    public ResponseEntity<?> searchFacturas (
        @RequestParam Integer ent,
        @RequestParam String eje,
        @RequestParam(required = false) String cgecod,
        @RequestParam(required = false) String main_filter,
        @RequestParam(required = false) Integer ej_factura,
        @RequestParam(required = false) String estado,
        @RequestParam(required = false) String fecha,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(defaultValue = "false") boolean noCont
    ) {
        try {
            FacturaSearch.FacturaSearchCriteria criteria = new FacturaSearch.FacturaSearchCriteria.Builder()
                .ent(ent)
                .eje(eje)
                .cgecod(cgecod)
                .mainFilter(main_filter)
                .ejFactura(ej_factura)
                .estado(estado)
                .fecha(fecha)
                .fromDate(fromDate)
                .toDate(toDate)
                .noCont(noCont)
                .build();
            
            List<FacWithTerProjection> facturas = facturaSearch.searchFactura(criteria);

            if (facturas.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            return ResponseEntity.ok(facturas);
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMessage());
        }
    }

    //adding a factura
    @PostMapping("/add-facturas")
    public ResponseEntity<?> addFacturas(
        @RequestBody List<FacturaInsertDto> facturas
    ) {
        try {
            FacturaInsertService.NamesResponse response = facturaInsertService.insertFacturas(facturas);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMessage());
        }
    }

    //modifying a factura
    public record facturaUpdate(String FACOBS, String CONCTP, String CONCPR, String CONCCR, String FACFPG, String FACOPG, String FACTPG, Integer FACOCT, String FACTXT, Integer tercod, String orgCode, String entidad) {}
    @PatchMapping("/update-factura/{ent}/{eje}/{facnum}")
    public ResponseEntity<?> updateFactura(
        @PathVariable Integer ent,
        @PathVariable String eje,
        @PathVariable Integer facnum,
        @RequestBody facturaUpdate payload
    ) {
        try {
            if (payload == null || payload.tercod() == null || payload.orgCode() == null || payload.entidad() == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Falta un dato obligatorio");
            }

            FacId id = new FacId(ent, eje, facnum);
            Optional<Fac> facOptio = facRepository.findById(id);
            if (facOptio.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            Integer terayt;
            TerId terId = new TerId(ent, payload.tercod());
            Optional<Ter> terOptio = terRepository.findById(terId);
            if (terOptio.isPresent()) {
                terayt = terOptio.get().getTERAYT();
            } else {
                terayt = null;
            }
            
            try {

                List<Tercero> terceros = sicalService.getTerceros(
                    null,
                    null,
                    String.valueOf(terayt),
                    payload.orgCode(),
                    payload.entidad(),
                    eje
                );

                Integer facoct = null;
                boolean hasActiveAccount = false;
                if (terceros != null && !terceros.isEmpty()) {
                    for (CuentaBancaria cuenta : terceros.get(0).getCuentasBancarias()) {
                        if (!"B".equalsIgnoreCase(cuenta.TDB_SIT())) {
                            String orden = cuenta.TDB_ORD();

                            if (orden == null || orden.isBlank() || payload.FACOCT() == null) {
                                hasActiveAccount = true;
                                break;
                            }

                            facoct = Integer.parseInt(orden);
                            if (Objects.equals(facoct, payload.FACOCT())) {
                                hasActiveAccount = true;
                                break;
                            }
                        }
                    }
                }
                if (hasActiveAccount) {
                    Fac factura = facOptio.get();
                    factura.setFACOBS(payload.FACOBS());
                    factura.setCONCTP(payload.CONCTP());
                    factura.setCONCPR(payload.CONCPR());
                    factura.setCONCCR(payload.CONCCR());
                    factura.setFACFPG(payload.FACFPG());
                    factura.setFACOPG(payload.FACOPG());
                    factura.setFACTPG(payload.FACTPG());
                    factura.setFACTXT(payload.FACTXT());
                    factura.setFACOCT(facoct);
                    facRepository.save(factura);

                    return ResponseEntity.noContent().build();
                } else {
                    return ResponseEntity.badRequest().body("Cuenta de tercero no existe o está de baja");
                }
            } catch (XmlParsingException exception) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Cuenta de tercero no existe o está de baja");
            }
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMessage());
        }
    }

    //search in contabilizacion
    @GetMapping("/contabilizacion/search")
    public ResponseEntity<?> searchContabilizacion(
        @RequestParam Integer ent,
        @RequestParam String eje,
        @RequestParam String cgecod,
        @RequestParam(defaultValue = "registro") String fechaType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta,
        @RequestParam(required = false) Integer facann,
        @RequestParam(required = false) String search 
    ) {
        try {
            FacContabilizacionSpecification.SearchCriteria criteria = new FacContabilizacionSpecification.SearchCriteria.Builder()
                .ent(ent)
                .eje(eje)
                .cgecod(cgecod)
                .fechaType(fechaType)
                .desde(desde)
                .hasta(hasta)
                .facann(facann)
                .search(search)
                .build();
            Specification<Fac> spec = FacContabilizacionSpecification.searchContabilizacion(criteria);

            List<Fac> facturas = facRepository.findAll(spec);

            if (facturas.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            return ResponseEntity.ok(facturas);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //selecting a factura for info updates upon a crud op done on facturas
    @GetMapping("/factura/{ent}/{eje}/{facnum}")
    public ResponseEntity<?> getFactura(
        @PathVariable Integer ent,
        @PathVariable String eje,
        @PathVariable Integer facnum
    ) {
        try {
            Optional<FacWithTerProjection> factura = facRepository.findByENTAndEJEAndFACNUM(ent, eje, facnum);
            if (factura.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            return ResponseEntity.ok(factura);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //contabilizar a factura
    public record Contabilizar(Integer ENT, String EJE, Integer FACNUM, String FACADO, LocalDateTime FACFCO, String CGECOD, Boolean ESCONTRATO) {}

    @PatchMapping("/contabilizar-facturas")
    public ResponseEntity<?> contabilizarFactura(
        @RequestBody Contabilizar payload
    ) {
        try {
            ResponseEntity<?> validation = validateContabilizarPayload(payload);
            if (validation != null) return validation;
            
            ResponseEntity<?> facturaResult = updateFacturaRecord(payload);
            if (facturaResult != null) return facturaResult;
            
            return ResponseEntity.noContent().build();
            
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    private ResponseEntity<?> validateContabilizarPayload(Contabilizar payload) {
        if (payload == null || payload.ENT() == null || payload.EJE() == null || 
            payload.FACNUM() == null || payload.FACADO() == null || payload.FACFCO() == null || 
            payload.CGECOD() == null || payload.ESCONTRATO() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Falta un dato obligatorio");
        }
        return null;
    }

    private ResponseEntity<?> updateFacturaRecord(Contabilizar payload) {
        FacId id = new FacId(payload.ENT(), payload.EJE(), payload.FACNUM());
        Optional<Fac> facturaOptio = facRepository.findById(id);
        
        if (facturaOptio.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Factura no encontrada");
        }
        
        Fac factura = facturaOptio.get();
        factura.setFACADO(payload.FACADO());
        factura.setFACFCO(payload.FACFCO());
        facRepository.save(factura);
        
        return null;
    }

    //deleting a factura
    public record facturaData(Integer ENT, String EJE, Integer FACNUM) {}
    @DeleteMapping("/factura-eliminar")
    public ResponseEntity<?> eliminarFactura(
        @RequestBody facturaData payload
    ) {
        try {
            if (payload == null || payload.ENT() == null || payload.EJE() == null || payload.FACNUM() == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Falta datos obligatorios");
            }

            FacId id = new FacId(payload.ENT(), payload.EJE(), payload.FACNUM());
            if (!facRepository.existsById(id)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            fdeRepository.deleteByENTAndEJEAndFACNUM(payload.ENT(), payload.EJE(), payload.FACNUM());
            fdtRepository.deleteByENTAndEJEAndFACNUM(payload.ENT(), payload.EJE(), payload.FACNUM());
            facRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //selecting for 413
    @GetMapping("/filter-413")
    public ResponseEntity<?> filterFacturas(
        @RequestParam Integer ent,
        @RequestParam String eje,
        @RequestParam String cge,
        @RequestParam(required = false) String main_search,
        @RequestParam(required = false) String fechaTipo,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) @RequestParam(required = false) LocalDateTime fromDate,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) @RequestParam(required = false) LocalDateTime toDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String sort,
        @RequestParam(defaultValue = "asc") String direction
    ) {
        try {
            List<Monitor413Dto> facturas = monitor413Search.monitorSearch(ent, eje, cge, main_search, fechaTipo, fromDate, toDate, page, size, sort, direction);
            if (facturas.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            return ResponseEntity.ok(facturas);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //counting for 413
    @GetMapping("/count-413")
    public ResponseEntity<?> countFacturas(
        @RequestParam Integer ent,
        @RequestParam String eje,
        @RequestParam String cge,
        @RequestParam(required = false) String main_search,
        @RequestParam(required = false) String fechaTipo,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) @RequestParam(required = false) LocalDateTime fromDate,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) @RequestParam(required = false) LocalDateTime toDate
    ) {
        try {
            long count = monitor413Search.countFacturas(ent, eje, cge, main_search, fechaTipo, fromDate, toDate);

            return ResponseEntity.ok(count);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //updating factura for 413
    public record FacturaContable(Integer ENT, String EJE, Integer FACNUM, String FACADO, LocalDateTime FACFCO) {}
    @PatchMapping("/contable-413")
    public ResponseEntity<?> Contable(
        @RequestBody FacturaContable payload
    ) {
        try {
            if (payload == null || payload.ENT() == null || payload.EJE() == null || payload.FACNUM() == null || payload.FACADO() == null || payload.FACFCO() == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Falta un dato obligatorio");
            }

            FacId id = new FacId(payload.ENT(), payload.EJE(), payload.FACNUM());
            Optional<Fac> factura = facRepository.findById(id);
            if (factura.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            Fac facturaUpdate = factura.get();
            facturaUpdate.setFACADO(payload.FACADO());
            facturaUpdate.setFACFCO(payload.FACFCO());
            facRepository.save(facturaUpdate);

            return ResponseEntity.noContent().build();
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }

    //transpaso de facturas fetch and search
    @GetMapping("/transpaso-facturas")
    public ResponseEntity<?> transpasoFacturas(
        @RequestParam Integer ent,
        @RequestParam String eje,
        @RequestParam String cgecod,
        @RequestParam(name = "main_search", required = false) String main_search,
        @RequestParam(defaultValue = "registro") String fechaType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta
    ) {
        try {
            Specification<Fac> spec = TranspasoFacturasSpecification.searchTranspaso(
                ent, eje, cgecod, main_search, fechaType, desde, hasta
            );

            List<Fac> facturas = facRepository.findAll(spec);

            if (facturas.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(SIN_RESULTADO);
            }

            return ResponseEntity.ok(facturas);
        } catch (DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ERROR + ex.getMostSpecificCause().getMessage());
        }
    }
}