package ru.MyCollection.App;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.MyCollection.App.model.RoleEntity;
import ru.MyCollection.App.repository.RoleRepository;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.nio.file.Path;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:account_flow;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS my_collection",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "jwt.app.secret=isolated-test-secret-with-at-least-32-bytes-only",
        "jwt.app.lifetime=3600000"
})
@AutoConfigureMockMvc
class AccountFlowIntegrationTests {
    @TempDir static Path uploads;
    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry properties) {
        properties.add("app.upload-directory", () -> uploads.toString());
    }
    @Autowired MockMvc mvc;
    @Autowired RoleRepository roles;
    @Autowired ObjectMapper mapper;

    @BeforeEach
    void roleExists() {
        if (roles.findByName("ROLE_USER").isEmpty()) roles.save(new RoleEntity(null, "ROLE_USER", false));
    }

    @Test
    void registrationLoginProfileAndRepeatLogin() throws Exception {
        var name = "collector_" + UUID.randomUUID().toString().substring(0, 8);
        var registration = mvc.perform(post("/registration").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"%s","email":"%s@example.test","password":"TestPassword123","confirmPassword":"TestPassword123"}
                """.formatted(name, name))).andExpect(status().isOk()).andReturn();
        long id = mapper.readTree(registration.getResponse().getContentAsString()).get("id").asLong();
        String token = login(name);
        mvc.perform(get("/user/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.id").value(id))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.profile").isEmpty());
        String body = """
                {"userId":%d,"publicName":"My collection","description":"Collecting coins"}
                """.formatted(id);
        mvc.perform(post("/registration/create_profile").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publicName").value("My collection"));
        mvc.perform(get("/user/me").header("Authorization", "Bearer " + login(name)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.description").value("Collecting coins"));
        mvc.perform(post("/registration/create_profile").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
        mvc.perform(post("/registration/create_profile").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body.replace("\"userId\":" + id, "\"userId\":" + (id + 1000))))
                .andExpect(status().isForbidden());
    }

    @Test
    void accountEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/user/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/user/me").header("Authorization", "Bearer invalid.token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/registration/create_profile").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":1,\"publicName\":\"Test\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/auth").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"missing_user\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String login(String name) throws Exception {
        var result = mvc.perform(post("/auth").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + name + "\",\"password\":\"TestPassword123\"}"))
                .andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void savesAvatarCoverAndLocationAndServesImagesThroughApiContext() throws Exception {
        var name = "images_" + UUID.randomUUID().toString().substring(0, 8);
        long userId = register(name);
        String token = login(name);
        long avatarId = upload(token, "avatar.png", "png");
        long coverId = upload(token, "cover.jpg", "jpg");
        String description = "Coins and books. ".repeat(30).strip();
        // Draft uploads are not public.
        mvc.perform(get("/api/files/" + avatarId).contextPath("/api")).andExpect(status().isNotFound());
        String body = """
                {"userId":%d,"publicName":"Gallery","description":"%s",
                 "avatarFileId":%d,"coverFileId":%d,"country":"Russia","city":"Moscow"}
                """.formatted(userId, description, avatarId, coverId);
        mvc.perform(post("/api/registration/create_profile").contextPath("/api")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.avatarFileId").value(avatarId))
                .andExpect(jsonPath("$.coverFileId").value(coverId))
                .andExpect(jsonPath("$.city").value("Moscow"))
                .andExpect(jsonPath("$.owner").doesNotExist());
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer " + login(name)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.avatarFileId").value(avatarId))
                .andExpect(jsonPath("$.profile.coverFileId").value(coverId))
                .andExpect(jsonPath("$.profile.country").value("Russia"))
                .andExpect(jsonPath("$.profile.description").value(description))
                .andExpect(jsonPath("$.profile.owner").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
        mvc.perform(get("/api/files/" + avatarId).contextPath("/api"))
                .andExpect(status().isOk()).andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(get("/api/files/" + coverId).contextPath("/api"))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));

        var other = "other_" + UUID.randomUUID().toString().substring(0, 8);
        long otherId = register(other);
        mvc.perform(post("/registration/create_profile").header("Authorization", "Bearer " + login(other))
                        .contentType(MediaType.APPLICATION_JSON).content(body.replace("\"userId\":" + userId, "\"userId\":" + otherId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsAnonymousInvalidAndOversizedUploadsAndIncompleteLocation() throws Exception {
        var bad = new MockMultipartFile("file", "fake.png", "image/png", "not an image".getBytes());
        mvc.perform(multipart("/api/files").file(bad).contextPath("/api")).andExpect(status().isUnauthorized());
        var name = "validate_" + UUID.randomUUID().toString().substring(0, 8);
        long id = register(name);
        String token = login(name);
        mvc.perform(multipart("/api/files").file(bad).contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/files").file(new MockMultipartFile("file", "big.png", "image/png", new byte[5 * 1024 * 1024 + 1]))
                        .contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isPayloadTooLarge());
        mvc.perform(post("/registration/create_profile").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"userId":%d,"publicName":"Test","country":"Russia"}
                                """.formatted(id)))
                .andExpect(status().isBadRequest());
    }

    private long register(String name) throws Exception {
        var result = mvc.perform(post("/registration").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"%s","email":"%s@example.test","password":"TestPassword123","confirmPassword":"TestPassword123"}
                """.formatted(name, name))).andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long upload(String token, String filename, String format) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), format, output);
        var result = mvc.perform(multipart("/api/files")
                        .file(new MockMultipartFile("file", filename, "image/" + format, output.toByteArray()))
                        .contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.uri").doesNotExist()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
