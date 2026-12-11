package ru.MyCollection.App;

import org.hamcrest.Matchers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.FileCategory;
import ru.MyCollection.App.repository.*;
import tools.jackson.databind.ObjectMapper;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:account_flow;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS my_collection",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "jwt.app.secret=isolated-test-secret-with-at-least-32-bytes-only", "jwt.app.lifetime=3600000"
})
@AutoConfigureMockMvc
class AccountFlowIntegrationTests {
    @TempDir static Path uploads;
    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry properties) {
        properties.add("app.upload.dir", () -> uploads.toString());
    }
    @Autowired MockMvc mvc;
    @Autowired RoleRepository roles;
    @Autowired FileTypeRepository fileTypes;
    @Autowired CountryRepository countries;
    @Autowired CityRepository cities;
    @Autowired LocationRepository locations;
    @Autowired ObjectMapper mapper;

    @BeforeEach
    void referenceData() {
        if (roles.findByName("ROLE_USER").isEmpty()) roles.save(new RoleEntity(null, "ROLE_USER", false));
        for (String extension : new String[]{"png", "jpg"}) {
            if (fileTypes.findByExtension(extension).isEmpty()) {
                fileTypes.save(new FileTypeEntity(null, extension, FileCategory.IMAGE, false));
            }
        }
    }

    @Test
    void createsProfileWithJwtOwnerAndLoadsItAfterRepeatLogin() throws Exception {
        String name = name(); long id = register(name); String token = login(name);
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.id").value(id))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist()).andExpect(jsonPath("$.profile").isEmpty());
        String body = """
                {"publicName":"My collection","description":"Collecting coins","avatarFileId":null,"coverFileId":null,"locationId":null}
                """;
        mvc.perform(post("/api/registration/profile").contextPath("/api").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.ownerId").value(id))
                .andExpect(jsonPath("$.publicName").value("My collection"));
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer " + login(name)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.description").value("Collecting coins"))
                .andExpect(jsonPath("$.profile.ownerId").value(id));
        mvc.perform(post("/api/registration/profile").contextPath("/api").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
    }

    @Test
    void allowsCorsPatchAndUpdatesOnlyWithAuthentication() throws Exception {
        String origin = "http://127.0.0.1:5173";
        mvc.perform(options("/api/users/me").contextPath("/api")
                .header("Origin", origin).header("Access-Control-Request-Method", "PATCH")
                .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Methods", Matchers.containsString("PATCH")));
        mvc.perform(patch("/api/users/me").contextPath("/api").header("Origin", origin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"publicName\":\"Updated\"}"))
                .andExpect(status().isUnauthorized());
        String name = name(); register(name); String token = login(name);
        mvc.perform(post("/api/registration/profile").contextPath("/api")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"publicName\":\"Original\"}")).andExpect(status().isCreated());
        mvc.perform(patch("/api/users/me").contextPath("/api").header("Origin", origin)
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"publicName\":\"Updated\",\"description\":\"New description\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.publicName").value("Updated"));
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.publicName").value("Updated"));
    }

    @Test
    void uploadsImagesCreatesLocatedProfileAndRestoresMediaFilenames() throws Exception {
        String name = name(); long userId = register(name); String token = login(name);
        var avatar = upload(token, "avatar.png", "png");
        var cover = upload(token, "cover.jpg", "jpg");
        var country = countries.save(new CountryEntity(null, "Country_" + name, null, false));
        var city = cities.save(new CityEntity(null, country, "Moscow", false));
        var location = locations.save(new LocationEntity(null, country, city));
        mvc.perform(get("/api/locations").contextPath("/api"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == " + city.getId() + ")].city").value("Moscow"));
        String description = "Coins and books. ".repeat(30).strip();
        String body = """
                {"publicName":"Gallery","description":"%s","avatarFileId":%d,"coverFileId":%d,"locationId":%d}
                """.formatted(description, avatar.id(), cover.id(), location.getId());
        mvc.perform(post("/api/registration/profile").contextPath("/api").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.ownerId").value(userId))
                .andExpect(jsonPath("$.avatarFileId").value(avatar.id()))
                .andExpect(jsonPath("$.coverFileId").value(cover.id()))
                .andExpect(jsonPath("$.avatarFilename").value(avatar.filename()))
                .andExpect(jsonPath("$.coverFilename").value(cover.filename()))
                .andExpect(jsonPath("$.locationId").value(location.getId()));
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer " + login(name)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.avatarFilename").value(avatar.filename()))
                .andExpect(jsonPath("$.profile.coverFilename").value(cover.filename()))
                .andExpect(jsonPath("$.profile.city").value("Moscow"))
                .andExpect(jsonPath("$.profile.description").value(description))
                .andExpect(jsonPath("$.profile.owner").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
        mvc.perform(get("/api/media/" + avatar.filename()).contextPath("/api"))
                .andExpect(status().isOk()).andExpect(content().contentType("image/png"));
        mvc.perform(get("/api/media/" + cover.filename()).contextPath("/api"))
                .andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));
        assertTrue(Files.size(uploads.resolve(avatar.filename())) > 0);
        assertTrue(Files.size(uploads.resolve(cover.filename())) > 0);
        String other = name(); register(other);
        mvc.perform(post("/api/registration/profile").contextPath("/api").header("Authorization", "Bearer " + login(other))
                        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    }

    @Test
    void requiresAuthenticationOnAccountProfileAndMediaEndpoints() throws Exception {
        mvc.perform(get("/api/user/me").contextPath("/api")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer invalid.token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/registration/profile").contextPath("/api").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"publicName\":\"Test\"}")).andExpect(status().isUnauthorized());
        mvc.perform(multipart("/api/media").file(new MockMultipartFile("file", "x.png", "image/png", new byte[]{1}))
                        .contextPath("/api")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUnknownFileTypesEmptyUploadsAndInvalidLocationIds() throws Exception {
        String name = name(); register(name); String token = login(name);
        mvc.perform(multipart("/api/media").file(new MockMultipartFile("file", "unknown.ext", "application/octet-stream", new byte[]{1}))
                        .contextPath("/api").header("Authorization", "Bearer " + token)).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/media").file(new MockMultipartFile("file", "empty.png", "image/png", new byte[0]))
                        .contextPath("/api").header("Authorization", "Bearer " + token)).andExpect(status().isBadRequest());
        mvc.perform(post("/api/registration/profile").contextPath("/api").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"publicName\":\"Test\",\"locationId\":999999}"))
                .andExpect(status().isBadRequest());
    }

    private String name() { return "collector_" + UUID.randomUUID().toString().substring(0, 8); }
    @Test
    void createsLocationReusesItAndAttachesItToProfile() throws Exception {
        String name = name(); register(name); String token = login(name);
        var country = countries.save(new CountryEntity(null, "Country_" + name, null, false));
        var city = cities.save(new CityEntity(null, country, "New City", false));
        mvc.perform(get("/api/locations").contextPath("/api"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.id == " + city.getId() + ")].city").value("New City"));
        String body = "{\"cityId\":" + city.getId() + "}";
        var result = mvc.perform(post("/api/locations").contextPath("/api").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andReturn();
        long id = mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/locations").contextPath("/api").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(post("/api/registration/profile").contextPath("/api").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"publicName\":\"Test\",\"locationId\":" + id + "}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/user/me").contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.profile.locationId").value(id))
                .andExpect(jsonPath("$.profile.city").value("New City"));
    }
    private long register(String name) throws Exception {
        var result = mvc.perform(post("/api/registration").contextPath("/api").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"%s","email":"%s@example.test","password":"TestPassword123","confirmPassword":"TestPassword123"}
                """.formatted(name, name))).andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
    private String login(String name) throws Exception {
        var result = mvc.perform(post("/api/auth").contextPath("/api").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + name + "\",\"password\":\"TestPassword123\"}"))
                .andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
    private record Upload(long id, String filename) {}
    private Upload upload(String token, String filename, String format) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB), format, output);
        var result = mvc.perform(multipart("/api/media")
                        .file(new MockMultipartFile("file", filename, "image/" + format, output.toByteArray()))
                        .contextPath("/api").header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn();
        var json = mapper.readTree(result.getResponse().getContentAsString());
        assertTrue(json.get("url").asText().endsWith("/api/media/" + json.get("filename").asText()));
        return new Upload(json.get("id").asLong(), json.get("filename").asText());
    }
}
