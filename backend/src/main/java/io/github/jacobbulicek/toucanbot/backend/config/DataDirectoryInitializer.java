package io.github.jacobbulicek.toucanbot.backend.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Creates the ~/.toucan-bot/data directory before any beans are wired, so that
 * JPA can open the SQLite file when the DataSource is first initialized.
 *
 * Registered via META-INF/spring.factories.
 */
public class DataDirectoryInitializer implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path dataDir = Paths.get(System.getProperty("user.home"), ".toucan-bot", "data");
        try {
            Files.createDirectories(dataDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create data directory " + dataDir, e);
        }
    }
}
