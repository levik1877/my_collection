package ru.MyCollection.App;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.security.core.userdetails.User;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import ru.MyCollection.App.service.LocationService;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.hasItem;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.repository.*;
import ru.MyCollection.App.security.JwtTokenUtils;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:social_api;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS my_collection",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false",
        "jwt.app.secret=isolated-test-secret-with-at-least-32-bytes-only", "jwt.app.lifetime=3600000",
        "app.upload.dir=${java.io.tmpdir}/my-collection-social-tests"
})
@AutoConfigureMockMvc
class AdminApiIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired ProfileRepository profiles;
    @Autowired PostRepository posts;
    @Autowired BanRepository bans;
    @Autowired PostVoteRepository votes;
    @Autowired JwtTokenUtils tokens;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder encoder;
    @Autowired LocationService locations;
    private UserEntity admin;
    private String authorization;

    private UserEntity user(String roleName) {
        var role = roles.findByName(roleName).orElseGet(() -> roles.save(new RoleEntity(null, roleName, false)));
        String name = "adminTest" + UUID.randomUUID().toString().replace("-", "");
        return users.save(new UserEntity(null, List.of(role), name, "hash", name + "@test.invalid", null,
                LocalDate.now(), null, null, false));
    }
    private String token(UserEntity user) {
        return "Bearer " + tokens.generateToken(User.withUsername(user.getUsername()).password("unused").roles("ADMIN").build());
    }
    @BeforeEach
    void setup() {
        roles.findByName("ROLE_USER").orElseGet(() -> roles.save(new RoleEntity(null, "ROLE_USER", false)));
        roles.findByName("ROLE_MODERATOR").orElseGet(() -> roles.save(new RoleEntity(null, "ROLE_MODERATOR", false)));
        admin = user("ROLE_ADMIN");
        authorization = token(admin);
    }
    private Map<String, Long> ref(long id) { return Map.of("id", id); }
    private String prefix(String table) { return "/admin/tables/" + table; }
    private String unique(String prefix) { return prefix + UUID.randomUUID().toString().replace("-", ""); }
    private long create(String table, Map<String, Object> body) throws Exception {
        var response = mvc.perform(post(prefix(table)).header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertFalse(response.contains("passwordHash"));
        return json.readTree(response).get("id").asLong();
    }

    @Test
    void rejectsExistingTokenWithBanDetailsWithoutPrivateUserFields() throws Exception {
        var target = user("ROLE_USER");
        String existingToken = token(target);
        mvc.perform(get("/user/me").header("Authorization", existingToken)).andExpect(status().isNotFound());
        bans.save(new BanEntity(null, target, "Session blocked", OffsetDateTime.now().plusHours(1),
                admin, OffsetDateTime.now(), false, BanStatus.BANNED, null, null));
        mvc.perform(get("/user/me").header("Authorization", existingToken))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value("BANNED"))
                .andExpect(jsonPath("$.message").value("Session blocked"))
                .andExpect(jsonPath("$.user.id").value(target.getId()))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.email").doesNotExist());
    }

    @Test
    void adminCrudCoversSchemaAndRelatedOptions() throws Exception {
        var ids = new LinkedHashMap<String, Long>();
        ids.put("role", create("role", Map.of("name", unique("ROLE_TEST_"))));
        String username = unique("created");
        ids.put("user", create("user", Map.of("username", username, "email", username + "@test.invalid", "password", "StrongPassword42",
                "roles", List.of(ref(roles.findByName("ROLE_USER").orElseThrow().getId())))));
        assertTrue(encoder.matches("StrongPassword42", users.findById(ids.get("user")).orElseThrow().getPasswordHash()));
        var owner = ref(ids.get("user"));
        ids.put("country", create("country", Map.of("name", "Test country")));
        ids.put("city", create("city", Map.of("name", "Test city", "country", ref(ids.get("country")))));
        ids.put("location", create("location", Map.of("country", ref(ids.get("country")), "city", ref(ids.get("city")))));
        ids.put("tag", create("tag", Map.of("name", unique("tag"))));
        ids.put("file_type", create("file_type", Map.of("extension", unique("ext"), "category", "IMAGE")));
        ids.put("uploaded_file", create("uploaded_file", Map.of("uploader", owner, "name", "Test image", "uri", "test.jpg", "sizeByte", 10, "type", ref(ids.get("file_type")))));
        ids.put("community", create("community", Map.of("name", "Test community", "ownerId", ids.get("user"), "tags", List.of(ref(ids.get("tag"))), "avatarFile", ref(ids.get("uploaded_file")))));
        ids.put("profile", create("profile", Map.of("owner", owner, "publicName", "Admin search profile", "community", ref(ids.get("community")), "location", ref(ids.get("location")))));
        ids.put("profile_subscription", create("profile_subscription", Map.of("user", ref(admin.getId()), "profile", ref(ids.get("profile")))));
        assertEquals(1L, profiles.findById(ids.get("profile")).orElseThrow().getSubscriberCount());
        ids.put("collection", create("collection", Map.of("owner", owner, "name", "Test collection", "tags", List.of(ref(ids.get("tag"))))));
        ids.put("item", create("item", Map.of("collectionId", ref(ids.get("collection")), "user", owner, "name", "Test item", "images", List.of(ref(ids.get("uploaded_file"))))));
        ids.put("post", create("post", Map.of("author", owner, "community", ref(ids.get("community")), "title", "Test post", "body", "Text", "media", List.of(ref(ids.get("uploaded_file"))))));
        ids.put("comment", create("comment", Map.of("post", ref(ids.get("post")), "author", owner, "body", "Test comment")));
        ids.put("post_report", create("post_report", Map.of("post", ref(ids.get("post")), "message", "Test report")));
        ids.put("comment_report", create("comment_report", Map.of("comment", ref(ids.get("comment")), "message", "Test report")));
        ids.put("sales_collection", create("sales_collection", Map.of("collection", ref(ids.get("collection")), "price", "12.50")));
        ids.put("sales_item", create("sales_item", Map.of("item", ref(ids.get("item")), "price", "12.50")));
        ids.put("request_collection", create("request_collection", Map.of("salesCollection", ref(ids.get("sales_collection")))));
        ids.put("request_item", create("request_item", Map.of("salesItem", ref(ids.get("sales_item")))));
        for (String kind : List.of("collection", "item")) {
            String table = kind + "_auction";
            ids.put(table, create(table, Map.of(kind, ref(ids.get(kind)), "startingPrice", 100, "bidStep", 10,
                    "startsAt", OffsetDateTime.now().plusHours(1).toString(), "endsAt", OffsetDateTime.now().plusHours(2).toString())));
            ids.put(table + "_bid", create(table + "_bid", Map.of("user", owner, "amount", 120)));
            mvc.perform(put(prefix(table) + "/" + ids.get(table)).header("Authorization", authorization)
                    .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("bids", List.of(ref(ids.get(table + "_bid")))))))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.bids[0].id").value(ids.get(table + "_bid")));
            ids.put("request_" + kind + "_auction", create("request_" + kind + "_auction", Map.of(kind + "Auction", ref(ids.get(table)))));
        }
        ids.put("ban", create("ban", Map.of("user", owner, "message", "Test ban", "moderator", ref(admin.getId()))));
        for (var entry : ids.entrySet()) {
            mvc.perform(get(prefix(entry.getKey())).header("Authorization", authorization).param("search", entry.getValue().toString()).param("size", "100"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[*].id").value(hasItem(entry.getValue().intValue())))
                    .andExpect(jsonPath("$.hasNext").value(false));
            mvc.perform(get(prefix(entry.getKey()) + "/options").header("Authorization", authorization).param("size", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].label").exists());
        }
        mvc.perform(get("/admin/users").header("Authorization", authorization).param("search", "Admin search profile"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(ids.get("user")))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
        for (int i = 0; i < 2; i++) mvc.perform(put("/admin/users/" + ids.get("user") + "/moderator").header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(delete("/admin/users/" + ids.get("user") + "/moderator").header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(delete(prefix("ban") + "/" + ids.get("ban")).header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(delete(prefix("location") + "/" + ids.get("location")).header("Authorization", authorization)).andExpect(status().isOk());
        assertTrue(locations.findById(ids.get("location")).isEmpty());
        mvc.perform(get(prefix("location")).header("Authorization", authorization).param("search", ids.get("location").toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].isDeleted").value(true));
        mvc.perform(delete(prefix("location") + "/" + ids.get("location") + "/permanent").header("Authorization", authorization)).andExpect(status().isConflict());
        mvc.perform(delete(prefix("profile_subscription") + "/" + ids.get("profile_subscription")).header("Authorization", authorization)).andExpect(status().isOk());
        assertEquals(0L, profiles.findById(ids.get("profile")).orElseThrow().getSubscriberCount());
        var temporary = create("tag", Map.of("name", unique("temporary")));
        mvc.perform(delete(prefix("tag") + "/" + temporary + "/permanent").header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(delete(prefix("tag") + "/" + temporary).header("Authorization", authorization)).andExpect(status().isNotFound());

        for (String kind : List.of("post", "comment")) {
            String table = kind + "_vote", key = ids.get(kind) + ":" + admin.getId();
            String body = json.writeValueAsString(Map.of("target", ref(ids.get(kind)), "user", ref(admin.getId()), "value", 1));
            mvc.perform(post(prefix(table)).header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
            mvc.perform(get(prefix(table)).header("Authorization", authorization).param("search", key))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].value").value(1));
            mvc.perform(put(prefix(table) + "/" + key).header("Authorization", authorization)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"value\":-1}")).andExpect(status().isOk());
            assertEquals(-1, profiles.findById(ids.get("profile")).orElseThrow().getReputation());
            mvc.perform(delete(prefix(table) + "/" + key).header("Authorization", authorization)).andExpect(status().isOk());
            assertEquals(0, profiles.findById(ids.get("profile")).orElseThrow().getReputation());
            if (kind.equals("post")) {
                assertEquals(0L, posts.findById(ids.get("post")).orElseThrow().getDownvoteCount());
                mvc.perform(put("/posts/" + ids.get("post") + "/vote").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\":1}")).andExpect(status().isOk());
                assertFalse(votes.findByTargetIdAndUserId(ids.get("post"), admin.getId()).orElseThrow().getIsDeleted());
                mvc.perform(delete(prefix(table) + "/" + key).header("Authorization", authorization)).andExpect(status().isOk());
            }
            mvc.perform(delete(prefix(table) + "/" + key + "/permanent").header("Authorization", authorization)).andExpect(status().isOk());
        }
    }

    @Test
    void deniesNonAdminsAndValidatesInputAndPagination() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isUnauthorized());
        for (String role : List.of("ROLE_USER", "ROLE_MODERATOR")) {
            var user = user(role);
            String token = token(user);
            mvc.perform(get("/admin/users").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(get(prefix("tag") + "/options").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(post(prefix("tag")).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"x\"}")).andExpect(status().isForbidden());
            mvc.perform(put(prefix("tag") + "/1").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
            mvc.perform(delete(prefix("tag") + "/1").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(delete(prefix("tag") + "/1/permanent").header("Authorization", token)).andExpect(status().isForbidden());
            mvc.perform(put("/admin/users/" + user.getId() + "/moderator").header("Authorization", token)).andExpect(status().isForbidden());
        }
        String name = unique("page_");
        create("tag", Map.of("name", name + "1")); create("tag", Map.of("name", name + "2"));
        mvc.perform(get(prefix("tag")).header("Authorization", authorization).param("search", name).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1)).andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get(prefix("tag")).header("Authorization", authorization).param("search", name).param("size", "1").param("page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(get(prefix("unknown")).header("Authorization", authorization)).andExpect(status().isNotFound());
        mvc.perform(get(prefix("tag")).header("Authorization", authorization).param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(post(prefix("user")).header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"bad\",\"email\":\"bad\",\"password\":\"x\"}")).andExpect(status().isBadRequest());
        mvc.perform(post(prefix("tag")).header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"#bad\"}")).andExpect(status().isBadRequest());
        mvc.perform(post(prefix("tag")).header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"x\",\"passwordHash\":\"bad\"}")).andExpect(status().isBadRequest());
    }
}
