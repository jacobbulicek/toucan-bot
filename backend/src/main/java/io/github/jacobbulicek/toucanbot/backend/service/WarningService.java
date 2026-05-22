package io.github.jacobbulicek.toucanbot.backend.service;

import io.github.jacobbulicek.toucanbot.backend.model.CreateWarningRequest;
import io.github.jacobbulicek.toucanbot.backend.model.DailyCount;
import io.github.jacobbulicek.toucanbot.backend.model.StatsResponse;
import io.github.jacobbulicek.toucanbot.backend.model.Warning;
import io.github.jacobbulicek.toucanbot.backend.model.WarningResponse;
import io.github.jacobbulicek.toucanbot.backend.repository.WarningRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class WarningService {

    private final WarningRepository repository;
    private final Clock clock;
    private final ZoneId zoneId;

    @Autowired
    public WarningService(WarningRepository repository) {
        this(repository, Clock.systemDefaultZone(), ZoneId.systemDefault());
    }

    public WarningService(WarningRepository repository, Clock clock, ZoneId zoneId) {
        this.repository = repository;
        this.clock = clock;
        this.zoneId = zoneId;
    }

    @Transactional(readOnly = true)
    public List<WarningResponse> listForUser(String discordUserId) {
        return repository.findByDiscordUserIdOrderByCreatedAtDesc(discordUserId).stream()
                .map(WarningResponse::from)
                .toList();
    }

    @Transactional
    public WarningResponse create(String discordUserId, CreateWarningRequest request) {
        Warning warning = new Warning(
                discordUserId,
                request.reason(),
                request.moderatorId(),
                Instant.now(clock)
        );
        Warning saved = repository.save(warning);
        return WarningResponse.from(saved);
    }

    @Transactional
    public boolean delete(String discordUserId, Long id) {
        Optional<Warning> existing = repository.findById(id);
        if (existing.isEmpty()) {
            return false;
        }
        Warning warning = existing.get();
        if (!warning.getDiscordUserId().equals(discordUserId)) {
            return false;
        }
        repository.delete(warning);
        return true;
    }

    @Transactional(readOnly = true)
    public StatsResponse statsForToday() {
        Instant startOfToday = LocalDate.now(clock.withZone(zoneId))
                .atStartOfDay(zoneId)
                .toInstant();
        long warningsToday = repository.countByCreatedAtAfter(startOfToday);
        return new StatsResponse(warningsToday, 0L, 0L);
    }

    @Transactional(readOnly = true)
    public List<DailyCount> warningsByDay(int days) {
        int windowDays = Math.max(1, days);
        LocalDate today = LocalDate.now(clock.withZone(zoneId));
        LocalDate startDate = today.minusDays(windowDays - 1L);
        Instant startInstant = startDate.atStartOfDay(zoneId).toInstant();

        Map<LocalDate, Long> counts = new HashMap<>();
        for (int i = 0; i < windowDays; i++) {
            counts.put(startDate.plusDays(i), 0L);
        }

        for (Instant when : repository.findCreatedAtSince(startInstant)) {
            LocalDate day = when.atZone(zoneId).toLocalDate();
            counts.merge(day, 1L, Long::sum);
        }

        List<DailyCount> result = new ArrayList<>(windowDays);
        for (int i = 0; i < windowDays; i++) {
            LocalDate day = startDate.plusDays(i);
            result.add(new DailyCount(day, counts.getOrDefault(day, 0L)));
        }
        return result;
    }
}
