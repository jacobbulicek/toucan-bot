package io.github.jacobbulicek.toucanbot.backend.controller;

import io.github.jacobbulicek.toucanbot.backend.model.DailyCount;
import io.github.jacobbulicek.toucanbot.backend.model.StatsResponse;
import io.github.jacobbulicek.toucanbot.backend.service.WarningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatsController.class)
class StatsControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    WarningService service;

    @Test
    void today_returnsStats() throws Exception {
        when(service.statsForToday()).thenReturn(new StatsResponse(4L, 0L, 0L));

        mvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.warningsToday").value(4))
                .andExpect(jsonPath("$.kicksToday").value(0))
                .andExpect(jsonPath("$.joinsToday").value(0));
    }

    @Test
    void warningsByDay_defaultsTo7Days() throws Exception {
        when(service.warningsByDay(7)).thenReturn(List.of(
                new DailyCount(LocalDate.of(2026, 3, 8), 0L),
                new DailyCount(LocalDate.of(2026, 3, 9), 2L)
        ));

        mvc.perform(get("/api/stats/warnings-by-day"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-03-08"))
                .andExpect(jsonPath("$[1].count").value(2));

        verify(service).warningsByDay(7);
    }

    @Test
    void warningsByDay_passesExplicitDaysParam() throws Exception {
        when(service.warningsByDay(3)).thenReturn(List.of());

        mvc.perform(get("/api/stats/warnings-by-day").param("days", "3"))
                .andExpect(status().isOk());

        verify(service).warningsByDay(3);
    }
}
