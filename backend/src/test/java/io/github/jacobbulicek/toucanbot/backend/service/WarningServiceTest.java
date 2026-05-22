package io.github.jacobbulicek.toucanbot.backend.service;

import io.github.jacobbulicek.toucanbot.backend.model.CreateWarningRequest;
import io.github.jacobbulicek.toucanbot.backend.model.DailyCount;
import io.github.jacobbulicek.toucanbot.backend.model.StatsResponse;
import io.github.jacobbulicek.toucanbot.backend.model.Warning;
import io.github.jacobbulicek.toucanbot.backend.model.WarningResponse;
import io.github.jacobbulicek.toucanbot.backend.repository.WarningRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WarningServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/New_York");
    private static final Instant FIXED_NOW =
            LocalDate.of(2026, 3, 10).atStartOfDay(ZONE).plusHours(14).toInstant();

    private WarningRepository repository;
    private WarningService service;

    @BeforeEach
    void setUp() {
        repository = mock(WarningRepository.class);
        service = new WarningService(repository, Clock.fixed(FIXED_NOW, ZONE), ZONE);
    }

    @Test
    void listForUser_mapsRepositoryResultsInOrder() {
        Warning a = warning(1L, "u1", "spam", "modA", FIXED_NOW.minusSeconds(60));
        Warning b = warning(2L, "u1", "rude", "modB", FIXED_NOW.minusSeconds(10));
        when(repository.findByDiscordUserIdOrderByCreatedAtDesc("u1")).thenReturn(List.of(b, a));

        List<WarningResponse> result = service.listForUser("u1");

        assertThat(result).extracting(WarningResponse::id).containsExactly(2L, 1L);
        assertThat(result).extracting(WarningResponse::reason).containsExactly("rude", "spam");
    }

    @Test
    void create_persistsWarningWithClockTimestamp() {
        when(repository.save(any(Warning.class))).thenAnswer(invocation -> {
            Warning input = invocation.getArgument(0);
            input.setId(42L);
            return input;
        });

        WarningResponse response = service.create("u1", new CreateWarningRequest("noise", "mod1"));

        ArgumentCaptor<Warning> captor = ArgumentCaptor.forClass(Warning.class);
        verify(repository).save(captor.capture());
        Warning saved = captor.getValue();
        assertThat(saved.getDiscordUserId()).isEqualTo("u1");
        assertThat(saved.getReason()).isEqualTo("noise");
        assertThat(saved.getModeratorId()).isEqualTo("mod1");
        assertThat(saved.getCreatedAt()).isEqualTo(FIXED_NOW);

        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.createdAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void delete_returnsTrue_whenWarningBelongsToUser() {
        Warning w = warning(7L, "u1", "x", "mod", FIXED_NOW);
        when(repository.findById(7L)).thenReturn(Optional.of(w));

        boolean removed = service.delete("u1", 7L);

        assertThat(removed).isTrue();
        verify(repository).delete(w);
    }

    @Test
    void delete_returnsFalse_andDoesNotDelete_whenIdMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        boolean removed = service.delete("u1", 99L);

        assertThat(removed).isFalse();
        verify(repository, never()).delete(any());
    }

    @Test
    void delete_returnsFalse_whenWarningBelongsToDifferentUser() {
        Warning w = warning(7L, "u2", "x", "mod", FIXED_NOW);
        when(repository.findById(7L)).thenReturn(Optional.of(w));

        boolean removed = service.delete("u1", 7L);

        assertThat(removed).isFalse();
        verify(repository, never()).delete(any());
    }

    @Test
    void statsForToday_usesStartOfTodayInConfiguredZone() {
        when(repository.countByCreatedAtAfter(any(Instant.class))).thenReturn(3L);

        StatsResponse stats = service.statsForToday();

        ArgumentCaptor<Instant> captor = ArgumentCaptor.forClass(Instant.class);
        verify(repository).countByCreatedAtAfter(captor.capture());
        Instant expected = LocalDate.of(2026, 3, 10).atStartOfDay(ZONE).toInstant();
        assertThat(captor.getValue()).isEqualTo(expected);

        assertThat(stats.warningsToday()).isEqualTo(3L);
        assertThat(stats.kicksToday()).isZero();
        assertThat(stats.joinsToday()).isZero();
    }

    @Test
    void warningsByDay_returnsContiguousWindowWithZeroFill() {
        Instant todayMidday = LocalDate.of(2026, 3, 10).atStartOfDay(ZONE).plusHours(12).toInstant();
        Instant yesterdayMorning = LocalDate.of(2026, 3, 9).atStartOfDay(ZONE).plusHours(9).toInstant();
        when(repository.findCreatedAtSince(any(Instant.class)))
                .thenReturn(List.of(yesterdayMorning, todayMidday, todayMidday));

        List<DailyCount> result = service.warningsByDay(3);

        assertThat(result).extracting(DailyCount::date).containsExactly(
                LocalDate.of(2026, 3, 8),
                LocalDate.of(2026, 3, 9),
                LocalDate.of(2026, 3, 10)
        );
        assertThat(result).extracting(DailyCount::count).containsExactly(0L, 1L, 2L);
    }

    @Test
    void warningsByDay_clampsNonPositiveDaysToOne() {
        when(repository.findCreatedAtSince(any(Instant.class))).thenReturn(List.of());

        assertThat(service.warningsByDay(0)).hasSize(1);
        assertThat(service.warningsByDay(-5)).hasSize(1);
    }

    private static Warning warning(Long id, String userId, String reason, String mod, Instant when) {
        Warning w = new Warning(userId, reason, mod, when);
        w.setId(id);
        return w;
    }
}
