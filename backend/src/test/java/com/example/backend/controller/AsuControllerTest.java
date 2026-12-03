package com.example.backend.controller;

import com.example.backend.config.TestSecurityConfig;
import com.example.backend.config.TestExceptionHandler;
import com.example.backend.dto.AsuSubfamiliaProjection;
import com.example.backend.dto.subfamiliaConsultaDto;
import com.example.backend.service.subfamiliaConsultaSearch;
import com.example.backend.sqlserver2.model.Asu;
import com.example.backend.sqlserver2.model.AsuId;
import com.example.backend.sqlserver2.repository.AsuRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AsuController.class)
@ActiveProfiles("test")
@Import({TestSecurityConfig.class, TestExceptionHandler.class})
public class AsuControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsuRepository asuRepository;

    @MockitoBean
    private subfamiliaConsultaSearch subfamiliaConsultaSearch;

    @Autowired
    private ObjectMapper objectMapper;

    private AsuSubfamiliaProjection projectedSubfamilia() {
        return new AsuSubfamiliaProjection() {
            @Override
            public Integer getENT() { return 1; }
            @Override
            public String getAFACOD() { return "AF"; }
            @Override
            public String getASUCOD() { return "Z"; }
            @Override
            public String getASUDES() { return "description"; }
            @Override
            public String getASUECO() { return "economic"; }
            @Override
            public Integer getMTACOD() { return 7; }
        };
    }

    @Test
    void getArtName_returnsListOr404() throws Exception {
        Asu a = new Asu(); a.setASUCOD("C1"); a.setASUDES("desc");
        when(asuRepository.findByENTAndAFACODAndASUCOD(1, "AF", "C1")).thenReturn(List.of(a));

        mockMvc.perform(get("/api/asu/art-name/1/AF/C1").accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        when(asuRepository.findByENTAndAFACODAndASUCOD(2, "AF", "XX")).thenReturn(List.of());
        mockMvc.perform(get("/api/asu/art-name/2/AF/XX"))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void getArtName_returns400OnDataAccessException() throws Exception {
        when(asuRepository.findByENTAndAFACODAndASUCOD(anyInt(), anyString(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/art-name/1/AF/C1"))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void getSubfamilias_returnsProjectedFieldsOr404() throws Exception {
        when(asuRepository.findProjectedByENTAndAFACOD(1, "AF"))
            .thenReturn(List.of(projectedSubfamilia()));

        mockMvc.perform(get("/api/asu/by-ent-afacod/1/AF").accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].ent").value(1))
            .andExpect(jsonPath("$[0].afacod").value("AF"))
            .andExpect(jsonPath("$[0].asucod").value("Z"))
            .andExpect(jsonPath("$[0].asudes").value("description"))
            .andExpect(jsonPath("$[0].asueco").value("economic"))
            .andExpect(jsonPath("$[0].mtacod").value(7))
            .andExpect(jsonPath("$[0].conn").doesNotExist())
            .andExpect(jsonPath("$[0].mta").doesNotExist());

        when(asuRepository.findProjectedByENTAndAFACOD(2, "XX")).thenReturn(List.of());
        mockMvc.perform(get("/api/asu/by-ent-afacod/2/XX"))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void getSubfamilias_returns400OnDataAccessException() throws Exception {
        when(asuRepository.findProjectedByENTAndAFACOD(anyInt(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/by-ent-afacod/1/AF"))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void subfamiliasConsulta_returnsPagedSearchResults() throws Exception {
        subfamiliaConsultaDto row = new subfamiliaConsultaDto(
            "AF",
            "S1",
            "Description",
            "EC",
            3,
            new subfamiliaConsultaDto.MtaDto("Warehouse")
        );
        when(subfamiliaConsultaSearch.searchSubfamiliaConsulta(
            1, "search", 2, 50, "asucod", "desc"
        )).thenReturn(List.of(row));

        mockMvc.perform(get("/api/asu/consulta-subfamilias")
                .param("ent", "1")
                .param("searchTerm", "search")
                .param("page", "2")
                .param("size", "50")
                .param("sort", "asucod")
                .param("direction", "desc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].afacod").value("AF"))
            .andExpect(jsonPath("$[0].asucod").value("S1"))
            .andExpect(jsonPath("$[0].asudes").value("Description"))
            .andExpect(jsonPath("$[0].asueco").value("EC"))
            .andExpect(jsonPath("$[0].mtacod").value(3))
            .andExpect(jsonPath("$[0].mta.mtades").value("Warehouse"));

        verify(subfamiliaConsultaSearch).searchSubfamiliaConsulta(
            1, "search", 2, 50, "asucod", "desc"
        );
    }

    @Test
    void subfamiliasConsulta_returns404WhenEmpty() throws Exception {
        when(subfamiliaConsultaSearch.searchSubfamiliaConsulta(
            1, null, 0, 20, null, "asc"
        )).thenReturn(List.of());

        mockMvc.perform(get("/api/asu/consulta-subfamilias").param("ent", "1"))
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void subfamiliasConsulta_returns400OnDataAccessException() throws Exception {
        when(subfamiliaConsultaSearch.searchSubfamiliaConsulta(
            anyInt(),
            nullable(String.class),
            anyInt(),
            anyInt(),
            nullable(String.class),
            anyString()
        )).thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/consulta-subfamilias").param("ent", "1"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void subfamiliasCount_returnsCountAndPassesSearchTerm() throws Exception {
        when(subfamiliaConsultaSearch.countAlbaranConsulta(1, "search")).thenReturn(12L);
        when(subfamiliaConsultaSearch.countAlbaranConsulta(1, null)).thenReturn(0L);

        mockMvc.perform(get("/api/asu/count-subfamilias")
                .param("ent", "1")
                .param("searchTerm", "search"))
            .andExpect(status().isOk())
            .andExpect(content().string("12"));

        mockMvc.perform(get("/api/asu/count-subfamilias").param("ent", "1"))
            .andExpect(status().isOk())
            .andExpect(content().string("0"));

        verify(subfamiliaConsultaSearch).countAlbaranConsulta(1, "search");
        verify(subfamiliaConsultaSearch).countAlbaranConsulta(1, null);
    }

    @Test
    void subfamiliasCount_returns400OnDataAccessException() throws Exception {
        when(subfamiliaConsultaSearch.countAlbaranConsulta(anyInt(), nullable(String.class)))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/count-subfamilias").param("ent", "1"))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void updateSubFamilia_returns400WhenASUDESNull() throws Exception {
        AsuId id = new AsuId(1, "AF", "S1");
        Asu existing = new Asu();
        when(asuRepository.findById(id)).thenReturn(Optional.of(existing));

        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("ASUDES", null);
        payload.put("ASUECO", "E");
        payload.put("MTACOD", 5);

        mockMvc.perform(patch("/api/asu/update-subfamilia/1/AF/S1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void updateSubFamilia_returns400WhenASUECONull() throws Exception {
        AsuId id = new AsuId(1, "AF", "S1");
        Asu existing = new Asu();
        when(asuRepository.findById(id)).thenReturn(Optional.of(existing));

        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("ASUDES", "new");
        payload.put("ASUECO", null);
        payload.put("MTACOD", 5);

        mockMvc.perform(patch("/api/asu/update-subfamilia/1/AF/S1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void updateSubFamilia_returns400WhenMTACODNull() throws Exception {
        AsuId id = new AsuId(1, "AF", "S1");
        Asu existing = new Asu();
        when(asuRepository.findById(id)).thenReturn(Optional.of(existing));

        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("ASUDES", "new");
        payload.put("ASUECO", "E");
        payload.put("MTACOD", null);

        mockMvc.perform(patch("/api/asu/update-subfamilia/1/AF/S1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void updateSubFamilia_successfulUpdate() throws Exception {
        AsuId id = new AsuId(1, "AF", "S1");
        Asu existing = new Asu();
        when(asuRepository.findById(id)).thenReturn(Optional.of(existing));

        Map<String,Object> payload = Map.of("ASUDES", "updated desc", "ASUECO", "E", "MTACOD", 10);
        mockMvc.perform(patch("/api/asu/update-subfamilia/1/AF/S1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNoContent());

        ArgumentCaptor<Asu> captor = ArgumentCaptor.forClass(Asu.class);
        verify(asuRepository).save(captor.capture());
        assertEquals("updated desc", captor.getValue().getASUDES());
        assertEquals("E", captor.getValue().getASUECO());
        assertEquals(10, captor.getValue().getMTACOD());
    }

    @Test
    void updateSubFamilia_returns400OnSaveException() throws Exception {
        AsuId id = new AsuId(1, "AF", "S1");
        Asu existing = new Asu();
        when(asuRepository.findById(id)).thenReturn(Optional.of(existing));
        when(asuRepository.save(Mockito.<Asu>any()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        Map<String,Object> payload = Map.of("ASUDES", "new", "ASUECO", "E", "MTACOD", 5);
        mockMvc.perform(patch("/api/asu/update-subfamilia/1/AF/S1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void updateSubFamilia_notFoundAndDbError() throws Exception {
        AsuId id = new AsuId(2, "AF", "NX");
        when(asuRepository.findById(id)).thenReturn(Optional.empty());

        Map<String,Object> payload = Map.of("ASUDES", "n", "ASUECO", "E", "MTACOD", 1);
        mockMvc.perform(patch("/api/asu/update-subfamilia/2/AF/NX")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));

        when(asuRepository.findById(Mockito.<AsuId>any()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));
        mockMvc.perform(patch("/api/asu/update-subfamilia/1/AF/S1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void insertSub_returns400WhenEntNull() throws Exception {
        Map<String,Object> payload = new java.util.HashMap<>();
        payload.put("ent", null);
        payload.put("afacod", "A");
        payload.put("asucod", "X");
        payload.put("asudes", "D");
        payload.put("asueco", "E");
        payload.put("mtacod", 1);

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void insertSub_returns400WhenAfacodNull() throws Exception {
        Map<String,Object> payload = new java.util.HashMap<>();
        payload.put("ent", 1);
        payload.put("afacod", null);
        payload.put("asucod", "X");
        payload.put("asudes", "D");
        payload.put("asueco", "E");
        payload.put("mtacod", 1);

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void insertSub_returns400WhenAsucodNull() throws Exception {
        Map<String,Object> payload = new java.util.HashMap<>();
        payload.put("ent", 1);
        payload.put("afacod", "A");
        payload.put("asucod", null);
        payload.put("asudes", "D");
        payload.put("asueco", "E");
        payload.put("mtacod", 1);

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void insertSub_returns400WhenAsudesNull() throws Exception {
        Map<String,Object> payload = new java.util.HashMap<>();
        payload.put("ent", 1);
        payload.put("afacod", "A");
        payload.put("asucod", "X");
        payload.put("asudes", null);
        payload.put("asueco", "E");
        payload.put("mtacod", 1);

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void insertSub_returns400WhenAsuEcoNull() throws Exception {
        Map<String,Object> payload = new java.util.HashMap<>();
        payload.put("ent", 1);
        payload.put("afacod", "A");
        payload.put("asucod", "X");
        payload.put("asudes", "D");
        payload.put("asueco", null);
        payload.put("mtacod", 1);

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void insertSub_returns400WhenMtacodNull() throws Exception {
        Map<String,Object> payload = new java.util.HashMap<>();
        payload.put("ent", 1);
        payload.put("afacod", "A");
        payload.put("asucod", "X");
        payload.put("asudes", "D");
        payload.put("asueco", "E");
        payload.put("mtacod", null);

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));
    }

    @Test
    void insertSub_successfulInsertAndErrors() throws Exception {
        Map<String,Object> payload = Map.of("ent", 1, "afacod", "A", "asucod", "X", "asudes", "D", "asueco", "E", "mtacod", 1);
        when(asuRepository.findByENTAndAFACODAndASUCOD(1, "A", "X")).thenReturn(List.of());

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isCreated());

        verify(asuRepository).save(Mockito.<Asu>any());

        Map<String,Object> missing = Map.of("ent", 1, "afacod", "A");
        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(missing)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Faltan datos obligatorios")));

        when(asuRepository.findByENTAndAFACODAndASUCOD(1, "A", "X")).thenReturn(List.of(new Asu()));
        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isConflict())
            .andExpect(content().string(containsString("Sin resultado")));
    }

    @Test
    void insertSub_returns400OnSaveException() throws Exception {
        Map<String,Object> payload = Map.of("ent", 1, "afacod", "A", "asucod", "X", "asudes", "D", "asueco", "E", "mtacod", 1);
        when(asuRepository.findByENTAndAFACODAndASUCOD(1, "A", "X")).thenReturn(List.of());
        when(asuRepository.save(Mockito.<Asu>any()))
            .thenThrow(new DataAccessResourceFailureException("DB down during insert"));

        mockMvc.perform(post("/api/asu/Insert-Subfamilia")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void getByEntAndAfacodOrAsucod_returnsCombinedDistinctList() throws Exception {
        Asu a1 = new Asu();
        a1.setASUCOD("A1");
        a1.setASUDES("Description 1");

        Asu a2 = new Asu();
        a2.setASUCOD("A2");
        a2.setASUDES("Description 2");

        // Same object in both lists so Stream.distinct() removes the duplicate
        when(asuRepository.findByENTAndAFACOD(1, "AF"))
            .thenReturn(List.of(a1, a2));

        when(asuRepository.findByENTAndASUCOD(1, "A1"))
            .thenReturn(List.of(a1));

        mockMvc.perform(get("/api/asu/by-ent/1/AF/A1")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void getByEntAndAfacodOrAsucod_returns400OnDataAccessException() throws Exception {
        when(asuRepository.findByENTAndAFACOD(anyInt(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/by-ent/1/AF/A1"))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void getByEntAndAsudesLike_returnsList() throws Exception {
        Asu a = new Asu();
        a.setASUCOD("S1");
        a.setASUDES("Test description");

        when(asuRepository.findAllByENTAndASUDESContaining(1, "Test"))
            .thenReturn(List.of(a));

        mockMvc.perform(get("/api/asu/by-ent-like/1/Test")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void getByEntAndAsudesLike_returns404WhenEmpty() throws Exception {
        when(asuRepository.findAllByENTAndASUDESContaining(1, "Nothing"))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/asu/by-ent-like/1/Nothing"))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void getByEntAndAsudesLike_returns400OnDataAccessException() throws Exception {
        when(asuRepository.findAllByENTAndASUDESContaining(anyInt(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/by-ent-like/1/Test"))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void subsFetching_returnsList() throws Exception {
        Asu a = new Asu();
        a.setASUCOD("S1");
        a.setASUDES("Description");

        when(asuRepository.findByENTAndAFACOD(1, "AF"))
            .thenReturn(List.of(a));

        mockMvc.perform(get("/api/asu/fetching-subs/1/AF")
                .accept(MediaType.APPLICATION_JSON))
            .andDo(print())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void subsFetching_returns404WhenEmpty() throws Exception {
        when(asuRepository.findByENTAndAFACOD(1, "AF"))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/asu/fetching-subs/1/AF"))
            .andDo(print())
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));
    }

    @Test
    void subsFetching_returns400OnDataAccessException() throws Exception {
        when(asuRepository.findByENTAndAFACOD(anyInt(), anyString()))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/asu/fetching-subs/1/AF"))
            .andDo(print())
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")));
    }

    @Test
    void subsFetching_returns400WhenEntNull() {
        ResponseEntity<?> response = new AsuController().subsFetching(null, "AF");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Faltan datos obligatorios.", response.getBody());
    }

    @Test
    void subsFetching_returns400WhenAfacodNull() {
        ResponseEntity<?> response = new AsuController().subsFetching(1, null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Faltan datos obligatorios.", response.getBody());
    }
}