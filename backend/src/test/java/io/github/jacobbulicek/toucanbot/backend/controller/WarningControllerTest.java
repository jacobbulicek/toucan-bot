package io.github.jacobbulicek.toucanbot.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.jacobbulicek.toucanbot.backend.model.CreateWarningRequest;
import io.github.jacobbulicek.toucanbot.backend.model.WarningResponse;
import io.github.jacobbulicek.toucanbot.backend.service.WarningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WarningController.class)
class WarningControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @MockBean
    WarningService service;

    @Test
    void list_returnsWarningsForUser() throws Exception {
        when(service.listForUser("u1")).thenReturn(List.of(
                new WarningResponse(1L, "u1", "spam", "mod", Instant.parse("2026-01-01T00:00:00Z"))
        ));

        mvc.perform(get("/api/users/u1/warnings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].reason").value("spam"))
                .andExpect(jsonPath("$[0].discordUserId").value("u1"));
    }

    @Test
    void create_returns201_andDelegatesToService() throws Exception {
        CreateWarningRequest body = new CreateWarningRequest("noise", "mod1");
        when(service.create(eq("u1"), any(CreateWarningRequest.class)))
                .thenReturn(new WarningResponse(5L, "u1", "noise", "mod1",
                        Instant.parse("2026-01-01T00:00:00Z")));

        mvc.perform(post("/api/users/u1/warnings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void create_returns400_whenReasonBlank() throws Exception {
        CreateWarningRequest bad = new CreateWarningRequest("   ", "mod1");

        mvc.perform(post("/api/users/u1/warnings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void delete_returns204_whenServiceReportsRemoved() throws Exception {
        when(service.delete("u1", 7L)).thenReturn(true);

        mvc.perform(delete("/api/users/u1/warnings/7"))
                .andExpect(status().isNoContent());

        verify(service).delete("u1", 7L);
    }

    @Test
    void delete_returns404_whenServiceReportsMissing() throws Exception {
        when(service.delete("u1", 999L)).thenReturn(false);

        mvc.perform(delete("/api/users/u1/warnings/999"))
                .andExpect(status().isNotFound());
    }
}
