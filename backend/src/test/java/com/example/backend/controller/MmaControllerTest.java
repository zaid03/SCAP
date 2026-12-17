package com.example.backend.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.backend.config.TestExceptionHandler;
import com.example.backend.config.TestSecurityConfig;
import com.example.backend.dto.SolicitudesProjection;
import com.example.backend.sqlserver2.repository.MmaRespository;

@WebMvcTest(controllers = MmaController.class)
@ActiveProfiles("test")
@Import({ TestSecurityConfig.class, TestExceptionHandler.class })
class MmaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MmaRespository mmaRespository;

    @Test
    void fetchSolicitudes_returnsResultsAndPassesPathParameters() throws Exception {
        when(mmaRespository.findByEntityAndYearAndMonth(1, 2025, 11))
            .thenReturn(List.of(projection()));

        mockMvc.perform(get("/api/mma/solicitudes-all/1/2025/11")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(content().string(containsString("321")));

        verify(mmaRespository).findByEntityAndYearAndMonth(1, 2025, 11);
    }

    @Test
    void fetchSolicitudes_returnsNotFoundWhenNoResults() throws Exception {
        when(mmaRespository.findByEntityAndYearAndMonth(1, 2025, 11))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/mma/solicitudes-all/1/2025/11")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound())
            .andExpect(content().string("Sin resultado"));

        verify(mmaRespository).findByEntityAndYearAndMonth(1, 2025, 11);
    }

    @Test
    void fetchSolicitudes_returnsBadRequestWhenRepositoryFails() throws Exception {
        when(mmaRespository.findByEntityAndYearAndMonth(1, 2025, 11))
            .thenThrow(new DataAccessResourceFailureException("DB down"));

        mockMvc.perform(get("/api/mma/solicitudes-all/1/2025/11")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Error :")))
            .andExpect(content().string(containsString("DB down")));

        verify(mmaRespository).findByEntityAndYearAndMonth(1, 2025, 11);
    }

    private SolicitudesProjection projection() {
        return new SolicitudesProjection() {
            @Override
            public Integer getMMANUM() {
                return 321;
            }

            @Override
            public String getDEPCOD() {
                return "D1";
            }

            @Override
            public String getARTCOD() {
                return "A1";
            }

            @Override
            public Double getMMAUNI() {
                return 2.5;
            }

            @Override
            public Double getMMAPRE() {
                return 10.0;
            }

            @Override
            public MagProjection getMag() {
                return () -> "D2";
            }
        };
    }
}
