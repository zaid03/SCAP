package com.example.backend.controller;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.config.TestExceptionHandler;
import com.example.backend.config.TestSecurityConfig;
import com.example.backend.dto.FacWithTerProjection;
import com.example.backend.dto.Monitor413Dto;
import com.example.backend.service.FacturaInsertService;
import com.example.backend.service.FacturaSearch;
import com.example.backend.service.Monitor413Search;
import com.example.backend.sqlserver2.model.Fac;
import com.example.backend.sqlserver2.model.FacId;
import com.example.backend.sqlserver2.model.Ter;
import com.example.backend.sqlserver2.model.TerId;
import com.example.backend.sqlserver2.repository.FacRepository;
import com.example.backend.sqlserver2.repository.FdeRepository;
import com.example.backend.sqlserver2.repository.FdtRepository;
import com.example.backend.sqlserver2.repository.GbsRepository;
import com.example.backend.sqlserver2.repository.TerRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.mock;
import com.example.backend.dto.CuentaBancaria;
import com.example.backend.dto.Tercero;
import com.example.backend.service.SicalService;

@WebMvcTest(controllers = FacController.class)
@ActiveProfiles("test")
@Import({TestSecurityConfig.class, TestExceptionHandler.class})
public class FacControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FacRepository facRepository;

    @MockitoBean
    private TerRepository terRepository;

    @MockitoBean
    private FacturaInsertService facturaInsertService;

    @MockitoBean
    private FdeRepository fdeRepository;

    @MockitoBean
    private FdtRepository fdtRepository;

    @MockitoBean
    private GbsRepository gbsRepository;

    @MockitoBean
    private FacturaSearch facturaSearch;

    @MockitoBean
    private Monitor413Search monitor413Search;

        @MockitoBean
    private SicalService sicalService;

    static class FacWithTerProjectionImpl implements FacWithTerProjection {
        private Integer ent; private String eje; private Integer facnum; private Integer tercod;
        private Integer concod;
        private String cgecod; private String facobs; private Double facimp; private Double faciec;
        private Double facidi; private String factdc; private Integer facann; private Integer facfac;
        private String facdoc; private LocalDateTime facdat; private LocalDateTime facfco; private String facado;
        private String factxt; private LocalDateTime facfre; private String conctp; private String concpr;
        private String conccr; private Integer facoct; private String facfpg; private String facopg;
        private String factpg; private Double facdto; private String terNom; private String terNif;

        public Integer getENT() { return ent; }
        public Integer getCONCOD() {return concod;}
        public String getEJE() { return eje; }
        public Integer getFACNUM() { return facnum; }
        public Integer getTERCOD() { return tercod; }
        public String getCGECOD() { return cgecod; }
        public String getFACOBS() { return facobs; }
        public Double getFACIMP() { return facimp; }
        public Double getFACIEC() { return faciec; }
        public Double getFACIDI() { return facidi; }
        public String getFACTDC() { return factdc; }
        public Integer getFACANN() { return facann; }
        public Integer getFACFAC() { return facfac; }
        public String getFACDOC() { return facdoc; }
        public LocalDateTime getFACDAT() { return facdat; }
        public LocalDateTime getFACFCO() { return facfco; }
        public String getFACADO() { return facado; }
        public String getFACTXT() { return factxt; }
        public LocalDateTime getFACFRE() { return facfre; }
        public String getCONCTP() { return conctp; }
        public String getCONCPR() { return concpr; }
        public String getCONCCR() { return conccr; }
        public Integer getFACOCT() { return facoct; }
        public String getFACFPG() { return facfpg; }
        public String getFACOPG() { return facopg; }
        public String getFACTPG() { return factpg; }
        public Double getFACDTO() { return facdto; }
        public String getTer_TERNOM() { return terNom; }
        public String getTer_TERNIF() { return terNif; }
    }

        private Map<String, Object> updatePayload() {
        Map<String, Object> p = new HashMap<>();
        p.put("FACOBS", "Observacion");
        p.put("CONCTP", "TP");
        p.put("CONCPR", "PR");
        p.put("CONCCR", "CR");
        p.put("FACFPG", "FPG");
        p.put("FACOPG", "OPG");
        p.put("FACTPG", "TPG");
        p.put("FACOCT", 5);
        p.put("tercod", 1);
        p.put("orgCode", "ORG");
        p.put("entidad", "ENT");
        return p;
    }

    private void mockTerceroConCuentaActiva() throws Exception {
        CuentaBancaria cuenta = mock(CuentaBancaria.class);
        when(cuenta.TDB_SIT()).thenReturn("A");
        Tercero tercero = mock(Tercero.class);
        when(tercero.getCuentasBancarias()).thenReturn(List.of(cuenta));
        when(sicalService.getTerceros(any(), any(), any(), any(), any(), any()))
            .thenReturn(List.of(tercero));
        Ter ter = new Ter();
        ter.setTERAYT(1);
        when(terRepository.findById(any(TerId.class))).thenReturn(Optional.of(ter));
    }

    @Test
    void getFacturas_returns200WithDto() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.ent = 1;
        projection.eje = "E1";
        projection.facnum = 123;
        projection.tercod = 1;
        projection.cgecod = "C1";
        projection.facobs = "OBS1";
        projection.facimp = 100.5;
        projection.faciec = 0.0;
        projection.facidi = 0.0;
        projection.factdc = "TDC";
        projection.facann = 0;
        projection.facfac = 0;
        projection.facdoc = "DOC";
        projection.facdat = null;
        projection.facfco = null;
        projection.facado = "ADO";
        projection.factxt = "TXT";
        projection.facfre = null;
        projection.conctp = "CTP";
        projection.concpr = "CPR";
        projection.conccr = "CCR";
        projection.facoct = 0;
        projection.facfpg = "FPG";
        projection.facopg = "OPG";
        projection.factpg = "TPG";
        projection.facdto = 0.0;
        projection.terNom = "Cliente X";
        projection.terNif = "NIF123";

        when(facRepository.findByENTAndEJEAndCGECODOrderByFACFREAsc(1, "E1", "C1"))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/1/E1/C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].facnum", is(123)))
            .andExpect(jsonPath("$[0].ter_TERNOM", is("Cliente X")));
    }

    @Test
    void getFacturas_returnsNotFoundWhenEmpty() throws Exception {
        when(facRepository.findByENTAndEJEAndCGECODOrderByFACFREAsc(1, "E1", "C1"))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/fac/1/E1/C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("Sin resultado")));
    }

    @Test
    void getFacturas_returnsBadRequestOnDataAccessException() throws Exception {
        when(facRepository.findByENTAndEJEAndCGECODOrderByFACFREAsc(anyInt(), anyString(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/fac/1/E1/C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

        @Test
    void addFacturas_returnsOkWithMessages() throws Exception {
        FacturaInsertService.NamesResponse response = new FacturaInsertService.NamesResponse(
            List.of(
                new FacturaInsertService.FacturaInfo(2024, "F", 1, ""),
                new FacturaInsertService.FacturaInfo(2024, "F", 2, "")
            ),
            List.of(),
            List.of()
        );
        when(facturaInsertService.insertFacturas(any())).thenReturn(response);

        List<Map<String, Object>> payload = List.of(new HashMap<>());

        mockMvc.perform(post("/api/fac/add-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.savedNames", hasSize(2)))
            .andExpect(jsonPath("$.unsavedNames", hasSize(0)))
            .andExpect(jsonPath("$.missingProviders", hasSize(0)));

        verify(facturaInsertService).insertFacturas(any());
    }

    @Test
    void addFacturas_returnsBadRequestOnException() throws Exception {
        when(facturaInsertService.insertFacturas(any()))
            .thenThrow(new RuntimeException("Insert failed"));

        mockMvc.perform(post("/api/fac/add-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(List.of())))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

        @Test
    void updateFactura_returnsNoContentOnSuccess() throws Exception {
        FacId id = new FacId(1, "E1", 100);
        when(facRepository.findById(id)).thenReturn(Optional.of(new Fac()));
        mockTerceroConCuentaActiva();

        mockMvc.perform(patch("/api/fac/update-factura/1/E1/100")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatePayload())))
            .andDo(print())
            .andExpect(status().isNoContent());

        verify(facRepository).save(any(Fac.class));
    }

    @Test
    void updateFactura_returnsNotFoundWhenMissing() throws Exception {
        FacId id = new FacId(9, "X", 999);
        when(facRepository.findById(id)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/fac/update-factura/9/X/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatePayload())))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void updateFactura_returnsNoContentWithMissingFields() throws Exception {
        FacId id = new FacId(1, "E1", 100);
        when(facRepository.findById(id)).thenReturn(Optional.of(new Fac()));
        mockTerceroConCuentaActiva();

        Map<String, Object> payload = new HashMap<>();
        payload.put("FACOBS", "Obs");
        payload.put("CONCTP", "TP");
        payload.put("tercod", 1);
        payload.put("orgCode", "ORG");
        payload.put("entidad", "ENT");

        mockMvc.perform(patch("/api/fac/update-factura/1/E1/100")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNoContent());

        verify(facRepository).save(any(Fac.class));
    }

    @Test
    void updateFactura_returnsBadRequestOnException() throws Exception {
        FacId id = new FacId(1, "E1", 100);
        when(facRepository.findById(id)).thenThrow(new DataAccessResourceFailureException("DB error"));

        mockMvc.perform(patch("/api/fac/update-factura/1/E1/100")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updatePayload())))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void searchContabilizacion_returnsOkWithResults() throws Exception {
        Fac f = new Fac();
        f.setENT(1);
        f.setEJE("E1");
        f.setFACNUM(200);
        when(facRepository.findAll(any(Specification.class))).thenReturn(List.of(f));

        mockMvc.perform(get("/api/fac/contabilizacion/search")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void searchContabilizacion_returnsNotFoundWhenEmpty() throws Exception {
        when(facRepository.findAll(any(Specification.class))).thenReturn(List.of());

        mockMvc.perform(get("/api/fac/contabilizacion/search")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void searchContabilizacion_returnsBadRequestOnException() throws Exception {
        when(facRepository.findAll(any(Specification.class)))
            .thenThrow(new DataAccessResourceFailureException("DB error"));

        mockMvc.perform(get("/api/fac/contabilizacion/search")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void contabilizarFactura_returnsBadRequestWhenPayloadNull() throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("ENT", 1);
        payload.put("EJE", null);
        payload.put("FACNUM", 100);
        payload.put("FACADO", "ADO");
        payload.put("FACFCO", "2026-01-22T12:00:00");
        payload.put("CGECOD", "C1");
        payload.put("ESCONTRATO", false);

        mockMvc.perform(patch("/api/fac/contabilizar-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Falta un dato obligatorio")));
    }

    @Test
    void contabilizarFactura_returnsNotFoundWhenFacturaMissing() throws Exception {
        when(facRepository.findById(any(FacId.class))).thenReturn(Optional.empty());

        Map<String, Object> payload = Map.of(
            "ENT", 1,
            "EJE", "E1",
            "FACNUM", 100,
            "FACADO", "ADO",
            "FACFCO", "2026-01-22T12:00:00",
            "CGECOD", "C1",
            "ESCONTRATO", false
        );

        mockMvc.perform(patch("/api/fac/contabilizar-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("Factura no encontrada")));
    }

    @Test
    void contabilizarFactura_returnsNoContentWithoutCheckingBolsa() throws Exception {
        FacId facId = new FacId(1, "E1", 100);
        Fac factura = new Fac();

        when(facRepository.findById(facId))
            .thenReturn(Optional.of(factura));

        Map<String, Object> payload = Map.of(
            "ENT", 1,
            "EJE", "E1",
            "FACNUM", 100,
            "FACADO", "ADO",
            "FACFCO", "2026-01-22T12:00:00",
            "CGECOD", "C1",
            "ESCONTRATO", false
        );

        mockMvc.perform(patch("/api/fac/contabilizar-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNoContent());

        verify(facRepository).save(any(Fac.class));
        verifyNoInteractions(gbsRepository);
    }

    @Test
    void contabilizarFactura_returnsNoContentOnSuccessWithContract() throws Exception {
        FacId facId = new FacId(1, "E1", 100);
        Fac factura = new Fac();
        when(facRepository.findById(facId)).thenReturn(Optional.of(factura));

        Map<String, Object> payload = Map.of(
            "ENT", 1,
            "EJE", "E1",
            "FACNUM", 100,
            "FACADO", "ADO",
            "FACFCO", "2026-01-22T12:00:00",
            "CGECOD", "C1",
            "ESCONTRATO", true
        );

        mockMvc.perform(patch("/api/fac/contabilizar-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNoContent());

        verify(facRepository).save(any(Fac.class));
        verify(fdeRepository, never()).findByENTAndEJEAndFACNUM(anyInt(), anyString(), anyInt());
    }

    @Test
    void contabilizarFactura_returnsNoContentWithoutUpdatingGbs() throws Exception {
        FacId facId = new FacId(1, "E1", 100);
        Fac factura = new Fac();

        when(facRepository.findById(facId))
            .thenReturn(Optional.of(factura));

        Map<String, Object> payload = Map.of(
            "ENT", 1,
            "EJE", "E1",
            "FACNUM", 100,
            "FACADO", "ADO",
            "FACFCO", "2026-01-22T12:00:00",
            "CGECOD", "C1",
            "ESCONTRATO", false
        );

        mockMvc.perform(patch("/api/fac/contabilizar-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNoContent());

        verify(facRepository).save(any(Fac.class));
        verifyNoInteractions(gbsRepository);
    }

    @Test
    void contabilizarFactura_returnsBadRequestOnException() throws Exception {
        when(facRepository.findById(any(FacId.class)))
            .thenThrow(new DataAccessResourceFailureException("DB error"));

        Map<String, Object> payload = Map.of(
            "ENT", 1,
            "EJE", "E1",
            "FACNUM", 100,
            "FACADO", "ADO",
            "FACFCO", "2026-01-22T12:00:00",
            "CGECOD", "C1",
            "ESCONTRATO", false
        );

        mockMvc.perform(patch("/api/fac/contabilizar-facturas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void searchFacturas_returnsOkWithAllParameters() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.ent = 1;
        projection.eje = "E1";
        projection.facnum = 100;
        projection.tercod = 1;
        projection.cgecod = "C1";
        projection.facimp = 500.0;
        projection.terNom = "Proveedor A";
        projection.terNif = "NIF001";

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("main_filter", "search")
                .param("ej_factura", "2024")
                .param("estado", "CONT")
                .param("fecha", "REGISTRO")
                .param("fromDate", "2026-01-01")
                .param("toDate", "2026-12-31")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].facnum", is(100)))
            .andExpect(jsonPath("$[0].ter_TERNOM", is("Proveedor A")));

        verify(facturaSearch).searchFactura(any(FacturaSearch.FacturaSearchCriteria.class));
    }

    @Test
    void searchFacturas_returnsOkWithOnlyRequiredParameters() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.ent = 1;
        projection.eje = "E1";
        projection.facnum = 200;
        projection.tercod = 2;
        projection.cgecod = "C1";
        projection.facimp = 250.0;
        projection.terNom = "Proveedor B";

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].facnum", is(200)));

        verify(facturaSearch).searchFactura(any(FacturaSearch.FacturaSearchCriteria.class));
    }

    @Test
    void searchFacturas_returnsOkWithPartialOptionalParameters() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.facnum = 300;
        projection.facimp = 750.50;
        projection.terNom = "Proveedor C";

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C2")
                .param("main_filter", "supplier")
                .param("estado", "NO_CONT")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].facnum", is(300)));
    }

    @Test
    void searchFacturas_returnsOkWithDateRangeOnly() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.facnum = 400;
        projection.facimp = 1200.0;

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("fecha", "FACTURA")
                .param("fromDate", "2026-03-01")
                .param("toDate", "2026-03-31")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void searchFacturas_returnsOkWithFromDateOnly() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.facnum = 500;

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("fecha", "REGISTRO")
                .param("fromDate", "2026-01-15")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk());

        verify(facturaSearch).searchFactura(any(FacturaSearch.FacturaSearchCriteria.class));
    }

    @Test
    void searchFacturas_returnsOkWithToDateOnly() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.facnum = 600;

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("fecha", "CONTABLE")
                .param("toDate", "2026-06-30")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk());
    }

    @Test
    void searchFacturas_returnsOkWithInvoiceYear() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.facnum = 700;
        projection.facann = 2024;

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("ej_factura", "2024")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].facann", is(2024)));
    }

    @Test
    void searchFacturas_returnsNotFoundWhenNoResults() throws Exception {
        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("main_filter", "nonexistent")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void searchFacturas_returnsNotFoundWhenEmptyResult() throws Exception {
        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "999")
                .param("eje", "E99")
                .param("cgecod", "C99")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void searchFacturas_returnsBadRequestOnServiceException() throws Exception {
        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenThrow(new RuntimeException("Service error"));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void searchFacturas_returnsBadRequestOnNullPointerException() throws Exception {
        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenThrow(new NullPointerException("Filter parameter is null"));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Filter parameter is null")));
    }

    @Test
    void searchFacturas_returnsOkWithMultipleResults() throws Exception {
        FacWithTerProjectionImpl proj1 = new FacWithTerProjectionImpl();
        proj1.facnum = 800;
        proj1.facimp = 100.0;
        proj1.terNom = "Prov 1";

        FacWithTerProjectionImpl proj2 = new FacWithTerProjectionImpl();
        proj2.facnum = 801;
        proj2.facimp = 200.0;
        proj2.terNom = "Prov 2";

        FacWithTerProjectionImpl proj3 = new FacWithTerProjectionImpl();
        proj3.facnum = 802;
        proj3.facimp = 300.0;
        proj3.terNom = "Prov 3";

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(proj1, proj2, proj3));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("estado", "CONT")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(3)))
            .andExpect(jsonPath("$[0].facnum", is(800)))
            .andExpect(jsonPath("$[1].facnum", is(801)))
            .andExpect(jsonPath("$[2].facnum", is(802)));
    }

    @Test
    void searchFacturas_returnsOkWithAllFiltersAndMultipleResults() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.ent = 1;
        projection.eje = "E1";
        projection.facnum = 900;
        projection.tercod = 5;
        projection.cgecod = "C1";
        projection.facimp = 5000.0;
        projection.faciec = 2000.0;
        projection.facidi = 1000.0;
        projection.facann = 2024;
        projection.facado = null;
        projection.terNom = "Big Supplier";
        projection.terNif = "NIF999";

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("main_filter", "12345")
                .param("ej_factura", "2024")
                .param("estado", "PTE_APL")
                .param("fecha", "REGISTRO")
                .param("fromDate", "2025-01-01")
                .param("toDate", "2026-12-31")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].facnum", is(900)))
            .andExpect(jsonPath("$[0].facann", is(2024)))
            .andExpect(jsonPath("$[0].ter_TERNOM", is("Big Supplier")));
    }

    @Test
    void searchFacturas_returnsBadRequestOnDataAccessException() throws Exception {
        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenThrow(new DataAccessResourceFailureException("Database connection failed"));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")))
            .andExpect(content().string(containsString("Database connection failed")));
    }

    @Test
    void searchFacturas_returnsOkWithEmptyStringFilters() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.facnum = 1000;

        when(facturaSearch.searchFactura(any(FacturaSearch.FacturaSearchCriteria.class)))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/search-factura")
                .param("ent", "1")
                .param("eje", "E1")
                .param("cgecod", "C1")
                .param("main_filter", "")
                .param("estado", "")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk());
    }

    @Test
    void getFacturasNoCont_returns200WithDto() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.ent = 1;
        projection.eje = "E1";
        projection.facnum = 321;
        projection.tercod = 2;
        projection.cgecod = "C1";
        projection.facobs = "OBS-NOCONT";
        projection.facimp = 150.0;
        projection.facado = null;
        projection.terNom = "Proveedor NC";
        projection.terNif = "NIF999";

        when(facRepository.findByENTAndEJEAndCGECODAndFACADOIsNullOrderByFACFREAsc(1, "E1", "C1"))
            .thenReturn(List.of(projection));

        mockMvc.perform(get("/api/fac/noCont/1/E1/C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].facnum", is(321)))
            .andExpect(jsonPath("$[0].ter_TERNOM", is("Proveedor NC")));

        verify(facRepository).findByENTAndEJEAndCGECODAndFACADOIsNullOrderByFACFREAsc(1, "E1", "C1");
    }

    @Test
    void getFacturasNoCont_returnsNotFoundWhenEmpty() throws Exception {
        when(facRepository.findByENTAndEJEAndCGECODAndFACADOIsNullOrderByFACFREAsc(1, "E1", "C1"))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/fac/noCont/1/E1/C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string(containsString("Sin resultado")));
    }

    @Test
    void getFacturasNoCont_returnsBadRequestOnDataAccessException() throws Exception {
        when(facRepository.findByENTAndEJEAndCGECODAndFACADOIsNullOrderByFACFREAsc(anyInt(), anyString(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/fac/noCont/1/E1/C1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void getFactura_returnsOkWhenFound() throws Exception {
        FacWithTerProjectionImpl projection = new FacWithTerProjectionImpl();
        projection.ent = 1;
        projection.eje = "E1";
        projection.facnum = 555;
        projection.terNom = "Proveedor Test";

        when(facRepository.findByENTAndEJEAndFACNUM(1, "E1", 555))
            .thenReturn(Optional.of(projection));

        mockMvc.perform(get("/api/fac/factura/1/E1/555")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("555")));

        verify(facRepository).findByENTAndEJEAndFACNUM(1, "E1", 555);
    }

    @Test
    void getFactura_returnsNotFoundWhenMissing() throws Exception {
        when(facRepository.findByENTAndEJEAndFACNUM(1, "E1", 999))
            .thenReturn(Optional.empty());

        mockMvc.perform(get("/api/fac/factura/1/E1/999")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void getFactura_returnsBadRequestOnDataAccessException() throws Exception {
        when(facRepository.findByENTAndEJEAndFACNUM(anyInt(), anyString(), anyInt()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/fac/factura/1/E1/555")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void eliminarFactura_returnsBadRequestWhenRequiredFieldIsMissing() throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("ENT", 1);
        payload.put("EJE", "E1");
        payload.put("FACNUM", null);

        mockMvc.perform(delete("/api/fac/factura-eliminar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isBadRequest())
            .andExpect(content().string("Falta datos obligatorios"));

        verifyNoInteractions(facRepository, fdeRepository, fdtRepository);
    }

    @Test
    void eliminarFactura_returnsNotFoundWithoutDeletingChildrenWhenFacturaDoesNotExist() throws Exception {
        FacId id = new FacId(1, "E1", 555);
        when(facRepository.existsById(id)).thenReturn(false);
        Map<String, Object> payload = Map.of("ENT", 1, "EJE", "E1", "FACNUM", 555);

        mockMvc.perform(delete("/api/fac/factura-eliminar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));

        verify(facRepository).existsById(id);
        verify(facRepository, never()).deleteById(any(FacId.class));
        verifyNoInteractions(fdeRepository, fdtRepository);
    }

    @Test
    void eliminarFactura_deletesDetailsAndFacturaWhenFound() throws Exception {
        FacId id = new FacId(1, "E1", 555);
        when(facRepository.existsById(id)).thenReturn(true);
        Map<String, Object> payload = Map.of("ENT", 1, "EJE", "E1", "FACNUM", 555);

        mockMvc.perform(delete("/api/fac/factura-eliminar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isNoContent())
            .andExpect(content().string(""));

        verify(facRepository).existsById(id);
        verify(fdeRepository).deleteByENTAndEJEAndFACNUM(1, "E1", 555);
        verify(fdtRepository).deleteByENTAndEJEAndFACNUM(1, "E1", 555);
        verify(facRepository).deleteById(id);
    }

    @Test
    void eliminarFactura_returnsBadRequestWhenRepositoryFails() throws Exception {
        FacId id = new FacId(1, "E1", 555);
        when(facRepository.existsById(id))
            .thenThrow(new DataAccessResourceFailureException("DB down"));
        Map<String, Object> payload = Map.of("ENT", 1, "EJE", "E1", "FACNUM", 555);

        mockMvc.perform(delete("/api/fac/factura-eliminar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));

        verifyNoInteractions(fdeRepository, fdtRepository);
        verify(facRepository, never()).deleteById(any(FacId.class));
    }

    @Test
    void filterFacturas_returnsResultsAndPassesFiltersAndPaging() throws Exception {
        LocalDateTime fromDate = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime toDate = LocalDateTime.of(2026, 1, 31, 23, 59);
        Monitor413Dto factura = new Monitor413Dto(
            555,
            null,
            null,
            "T",
            2025,
            12,
            "INV-555",
            42,
            7,
            null,
            "C1",
            "Description",
            null,
            100.0,
            60.0,
            40.0,
            0.0,
            null,
            null,
            null,
            null,
            "OPG",
            "TPG",
            "Observation",
            15,
            new Monitor413Dto.TerDto("Proveedor", "NIF-42")
        );
        when(monitor413Search.monitorSearch(
            1, "2026", "C1", "Proveedor", "registro",
            fromDate, toDate, 2, 50, "facnum", "desc"
        )).thenReturn(List.of(factura));

        mockMvc.perform(get("/api/fac/filter-413")
                .param("ent", "1")
                .param("eje", "2026")
                .param("cge", "C1")
                .param("main_search", "Proveedor")
                .param("fechaTipo", "registro")
                .param("fromDate", "2026-01-01T00:00:00")
                .param("toDate", "2026-01-31T23:59:00")
                .param("page", "2")
                .param("size", "50")
                .param("sort", "facnum")
                .param("direction", "desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].facnum").value(555))
            .andExpect(jsonPath("$[0].facdoc").value("INV-555"))
            .andExpect(jsonPath("$[0].ter.ternom").value("Proveedor"))
            .andExpect(jsonPath("$[0].ter.ternif").value("NIF-42"));

        verify(monitor413Search).monitorSearch(
            1, "2026", "C1", "Proveedor", "registro",
            fromDate, toDate, 2, 50, "facnum", "desc"
        );
    }

    @Test
    void filterFacturas_returnsNotFoundWhenNoResults() throws Exception {
        when(monitor413Search.monitorSearch(
            1, "2026", "C1", null, null, null, null,
            0, 20, null, "asc"
        )).thenReturn(List.of());

        mockMvc.perform(get("/api/fac/filter-413")
                .param("ent", "1")
                .param("eje", "2026")
                .param("cge", "C1"))
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void filterFacturas_returnsBadRequestOnDataAccessException() throws Exception {
        when(monitor413Search.monitorSearch(
            1, "2026", "C1", null, null, null, null,
            0, 20, null, "asc"
        )).thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/fac/filter-413")
                .param("ent", "1")
                .param("eje", "2026")
                .param("cge", "C1"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void countFacturas_returnsCountAndPassesFilters() throws Exception {
        LocalDateTime fromDate = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime toDate = LocalDateTime.of(2026, 1, 31, 23, 59);
        when(monitor413Search.countFacturas(
            1, "2026", "C1", "Proveedor", "factura", fromDate, toDate
        )).thenReturn(37L);

        mockMvc.perform(get("/api/fac/count-413")
                .param("ent", "1")
                .param("eje", "2026")
                .param("cge", "C1")
                .param("main_search", "Proveedor")
                .param("fechaTipo", "factura")
                .param("fromDate", "2026-01-01T00:00:00")
                .param("toDate", "2026-01-31T23:59:00"))
            .andExpect(status().isOk())
            .andExpect(content().string("37"));

        verify(monitor413Search).countFacturas(
            1, "2026", "C1", "Proveedor", "factura", fromDate, toDate
        );
    }

    @Test
    void countFacturas_returnsBadRequestOnDataAccessException() throws Exception {
        when(monitor413Search.countFacturas(
            1, "2026", "C1", null, null, null, null
        )).thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/fac/count-413")
                .param("ent", "1")
                .param("eje", "2026")
                .param("cge", "C1"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void contable413_updatesFacturaAndReturnsNoContent() throws Exception {
        LocalDateTime fechaContable = LocalDateTime.of(2026, 12, 11, 10, 30);
        FacId id = new FacId(1, "2026", 123);
        Fac factura = new Fac();
        when(facRepository.findById(id)).thenReturn(Optional.of(factura));

        mockMvc.perform(patch("/api/fac/contable-413")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "ENT", 1,
                    "EJE", "2026",
                    "FACNUM", 123,
                    "FACADO", "OP-456",
                    "FACFCO", fechaContable.toString()
                ))))
            .andExpect(status().isNoContent());

        assertEquals("OP-456", factura.getFACADO());
        assertEquals(fechaContable, factura.getFACFCO());
        verify(facRepository).save(factura);
    }

    @Test
    void contable413_returnsBadRequestWhenRequiredFieldIsMissing() throws Exception {
        mockMvc.perform(patch("/api/fac/contable-413")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "ENT", 1,
                    "EJE", "2026",
                    "FACNUM", 123,
                    "FACADO", "OP-456"
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(content().string("Falta un dato obligatorio"));

        verifyNoInteractions(facRepository);
    }

    @Test
    void contable413_returnsNotFoundWhenFacturaDoesNotExist() throws Exception {
        FacId id = new FacId(1, "2026", 123);
        when(facRepository.findById(id)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/api/fac/contable-413")
                .contentType(MediaType.APPLICATION_JSON)
                .content(contable413Payload()))
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));

        verify(facRepository, never()).save(any(Fac.class));
    }

    @Test
    void contable413_returnsBadRequestWhenRepositoryFails() throws Exception {
        FacId id = new FacId(1, "2026", 123);
        when(facRepository.findById(id))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(patch("/api/fac/contable-413")
                .contentType(MediaType.APPLICATION_JSON)
                .content(contable413Payload()))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));

        verify(facRepository, never()).save(any(Fac.class));
    }

    private String contable413Payload() throws Exception {
        return objectMapper.writeValueAsString(Map.of(
            "ENT", 1,
            "EJE", "2026",
            "FACNUM", 123,
            "FACADO", "OP-456",
            "FACFCO", "2026-12-11T10:30:00"
        ));
    }
}