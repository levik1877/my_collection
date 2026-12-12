package ru.MyCollection.App;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.springframework.mock.env.MockEnvironment;
import tools.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;
import ru.MyCollection.App.service.GigaChatService;
import ru.MyCollection.App.dto.TagSuggestionDto;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class GigaChatServiceTests {
    @Test
    @EnabledIfSystemProperty(named = "gigachat.live-test", matches = "true")
    void liveGenerationWithConfiguredCredentials() throws Exception {
        var values = new Properties();
        try (var reader = Files.newBufferedReader(Path.of(".env"), StandardCharsets.UTF_8)) { values.load(reader); }
        var env = new MockEnvironment()
                .withProperty("gigachat.config.authorization_key", values.getProperty("GIGACHAT_AUTHORIZATION_KEY"))
                .withProperty("gigachat.config.scope", values.getProperty("GIGACHAT_SCOPE"));
        var service = new GigaChatService(env, new ObjectMapper());
        var tags = service.suggest(new TagSuggestionDto(TagSuggestionDto.Type.COLLECTION,
                "Монеты Российской империи", "Серебряные монеты девятнадцатого века"));
        assertFalse(tags.isEmpty());
        System.out.println("Live GigaChat tags: " + String.join(" ", tags));
    }

    @Test
    void normalizesAndRejectsInvalidOutput() {
        assertEquals(List.of("Монеты", "Серебро"), GigaChatService.parseTags("монеты МОНЕТЫ Серебро"));
        assertEquals(List.of("Коллекция", "Монеты", "Империя", "Серебряные", "Век"), GigaChatService.parseTags("Коллекция Монеты Империя Серебряные XIX век"));
        for (String invalid : List.of("#Монеты", "Монеты, Серебро", "Tags", "", "Монеты\nОбъяснение:"))
            assertThrows(ResponseStatusException.class, () -> GigaChatService.parseTags(invalid));
    }
    @Test
    void exchangesAndCachesTokenAndSendsTextContract() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var authorizations = new AtomicInteger();
        var mapper = new ObjectMapper();
        server.createContext("/oauth", exchange -> {
            authorizations.incrementAndGet();
            assertEquals("Basic test-key", exchange.getRequestHeaders().getFirst("Authorization"));
            assertNotNull(exchange.getRequestHeaders().getFirst("RqUID"));
            assertEquals("scope=GIGACHAT_API_PERS", new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] data = ("{\"access_token\":\"token\",\"expires_at\":" + (System.currentTimeMillis() + 1800000) + "}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, data.length); exchange.getResponseBody().write(data); exchange.close();
        });
        server.createContext("/chat", exchange -> {
            assertEquals("Bearer token", exchange.getRequestHeaders().getFirst("Authorization"));
            var body = mapper.readTree(exchange.getRequestBody().readAllBytes());
            assertEquals("system", body.path("messages").path(0).path("role").asText());
            assertTrue(body.path("messages").path(1).path("content").asText().contains("Монеты"));
            byte[] data = "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"Монеты Серебро История\"}}]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, data.length); exchange.getResponseBody().write(data); exchange.close();
        });
        server.start();
        try {
            var env = new MockEnvironment().withProperty("gigachat.config.authorization_key", "test-key")
                    .withProperty("gigachat.config.oauth-url", "http://127.0.0.1:" + server.getAddress().getPort() + "/oauth")
                    .withProperty("gigachat.config.chat-url", "http://127.0.0.1:" + server.getAddress().getPort() + "/chat");
            var service = new GigaChatService(env, mapper);
            var input = new TagSuggestionDto(TagSuggestionDto.Type.COLLECTION, "Монеты", "Серебро");
            assertEquals(3, service.suggest(input).size());
            service.suggest(input);
            assertEquals(1, authorizations.get());
        } finally { server.stop(0); }
    }
}
