package edu.sst.campusequipmentlending;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Starts the application twice on one on-disk database, using the real ddl-auto setting. */
class RestartTests {

    @TempDir
    Path directory;

    @Test
    void recordsSurviveARestart() {
        JsonNode desk;
        JsonNode item;
        try (ConfigurableApplicationContext app = start()) {
            ApiClient api = client(app);
            desk = api.post("/api/profiles", """
                    {"name":"Desk","email":"desk@example.test","description":"Audio","tags":["audio"]}""").body();
            item = api.post("/api/listings", """
                    {"name":"Mic","description":"USB mic","tags":["mic"],"ownerId":%d}"""
                    .formatted(desk.get("id").asLong())).body();
        }
        try (ConfigurableApplicationContext app = start()) {
            ApiClient api = client(app);
            assertThat(api.get("/api/profiles/" + desk.get("id")).body()).isEqualTo(desk);
            assertThat(api.get("/api/listings/by-owner/" + desk.get("id")).body().get("content").get(0)).isEqualTo(item);
        }
    }

    private ConfigurableApplicationContext start() {
        return new SpringApplicationBuilder(CampusEquipmentLendingApplication.class).run(
                "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:" + directory.resolve("lending")
                        + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
                "--spring.datasource.username=sa",
                "--spring.datasource.password=");
    }

    private ApiClient client(ConfigurableApplicationContext app) {
        return new ApiClient(app.getEnvironment().getRequiredProperty("local.server.port", Integer.class));
    }
}
