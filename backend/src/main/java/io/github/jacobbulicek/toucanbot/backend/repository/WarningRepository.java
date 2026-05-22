package io.github.jacobbulicek.toucanbot.backend.repository;

import io.github.jacobbulicek.toucanbot.backend.model.Warning;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface WarningRepository extends JpaRepository<Warning, Long> {

    List<Warning> findByDiscordUserIdOrderByCreatedAtDesc(String discordUserId);

    long countByCreatedAtAfter(Instant since);

    @Query("SELECT w.createdAt FROM Warning w WHERE w.createdAt >= :since ORDER BY w.createdAt ASC")
    List<Instant> findCreatedAtSince(@Param("since") Instant since);
}
