package com.travelassistant.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseProfileConfigurationTest {
    @Test
    void defaultProfileUsesPersistentH2FileForZeroSetupLocalRuns() throws Exception {
        Properties properties = loadProperties("application.properties");

        assertEquals("org.h2.Driver", properties.getProperty("spring.datasource.driver-class-name"));
        assertTrue(properties.getProperty("spring.datasource.url").startsWith("jdbc:h2:file:./data/travel_assistant"));
        assertEquals("update", properties.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("never", properties.getProperty("spring.sql.init.mode"));
        assertEquals("true", properties.getProperty("spring.h2.console.enabled"));
    }

    @Test
    void defaultProfileKeepsCriticalSettingsOnStandalonePropertyLines() throws Exception {
        List<String> activeLines = Files.readAllLines(Path.of("src/main/resources/application.properties"), StandardCharsets.UTF_8)
                .stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .filter(line -> !line.startsWith("#"))
                .collect(Collectors.toList());

        assertTrue(activeLines.stream().anyMatch(line -> line.startsWith("spring.datasource.url=jdbc:h2:file:./data/travel_assistant")),
                "spring.datasource.url must be an active standalone property, not part of a comment");
        assertTrue(activeLines.contains("spring.h2.console.enabled=true"),
                "spring.h2.console.enabled must be an active standalone property, not part of a comment");
        assertTrue(activeLines.contains("admin-auth.username=${ADMIN_USERNAME:admin}"),
                "admin-auth.username must be an active standalone property, not part of a comment");
    }

    @Test
    void mysqlProfileUsesMySqlDriverAndEnvironmentPlaceholders() throws Exception {
        Properties properties = loadProperties("application-mysql.properties");

        assertEquals("com.mysql.cj.jdbc.Driver", properties.getProperty("spring.datasource.driver-class-name"));
        assertTrue(properties.getProperty("spring.datasource.url").contains("${MYSQL_HOST:127.0.0.1}"));
        assertTrue(properties.getProperty("spring.datasource.url").contains("${MYSQL_PORT:3306}"));
        assertTrue(properties.getProperty("spring.datasource.url").contains("${MYSQL_DATABASE:travel_assistant}"));
        assertEquals("${MYSQL_USERNAME:root}", properties.getProperty("spring.datasource.username"));
        assertEquals("${MYSQL_PASSWORD:}", properties.getProperty("spring.datasource.password"));
    }

    @Test
    void mysqlProfileDoesNotImportDemoSeedDataAutomatically() throws Exception {
        Properties properties = loadProperties("application-mysql.properties");

        assertEquals("update", properties.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("never", properties.getProperty("spring.sql.init.mode"));
        assertEquals("false", properties.getProperty("spring.h2.console.enabled"));
    }

    @Test
    void pomContainsMysqlRuntimeDependency() throws Exception {
        String pom = Files.readString(Path.of("pom.xml"), StandardCharsets.UTF_8);

        assertTrue(pom.contains("<artifactId>mysql-connector-j</artifactId>"));
        assertTrue(pom.contains("<scope>runtime</scope>"));
        assertFalse(pom.contains("<artifactId>mysql-connector-java</artifactId>"));
    }

    private Properties loadProperties(String classpathLocation) throws IOException {
        ClassPathResource resource = new ClassPathResource(classpathLocation);
        if (Files.exists(Path.of("src/main/resources", classpathLocation))) {
            Properties properties = new Properties();
            properties.load(Files.newInputStream(Path.of("src/main/resources", classpathLocation)));
            return properties;
        }
        assertTrue(resource.exists(), classpathLocation + " should exist");
        Properties properties = new Properties();
        properties.load(resource.getInputStream());
        return properties;
    }
}
