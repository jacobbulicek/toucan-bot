package io.github.jacobbulicek.toucanbot.backend.controller;

import io.github.jacobbulicek.toucanbot.backend.model.DailyCount;
import io.github.jacobbulicek.toucanbot.backend.model.StatsResponse;
import io.github.jacobbulicek.toucanbot.backend.service.WarningService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final WarningService warningService;

    public StatsController(WarningService warningService) {
        this.warningService = warningService;
    }

    @GetMapping
    public StatsResponse today() {
        return warningService.statsForToday();
    }

    @GetMapping("/warnings-by-day")
    public List<DailyCount> warningsByDay(@RequestParam(name = "days", defaultValue = "7") int days) {
        return warningService.warningsByDay(days);
    }
}
