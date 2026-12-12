package ru.MyCollection.App;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.security.core.userdetails.User;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.MyCollection.App.service.GigaChatService;
import ru.MyCollection.App.dto.TagSuggestionDto;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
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
class TagGenerationIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired TagRepository tags;
    @Autowired UserRepository users;
    @Autowired JwtTokenUtils tokens;
    @MockitoBean GigaChatService gigaChat;
    @Test
    void savesAndReusesTagsAndRequiresLogin() throws Exception {
        String body = "{\"type\":\"POST\",\"title\":\"Монеты\",\"description\":\"Серебро\"}";
        mvc.perform(post("/tags/suggest").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is4xxClientError());
        var existing = tags.save(new TagEntity(null, "Монеты", false));
        when(gigaChat.suggest(any(TagSuggestionDto.class))).thenReturn(List.of("Монеты", "Серебро"));
        for (int i = 0; i < 2; i++) {
            String name = "giga" + UUID.randomUUID().toString().replace("-", "");
            users.save(new UserEntity(null, List.of(), name, "hash", name + "@test.invalid", null, LocalDate.now(), null, null, false));
            String token = "Bearer " + tokens.generateToken(User.withUsername(name).password("unused").roles("USER").build());
            mvc.perform(post("/tags/suggest").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(existing.getId()))
                    .andExpect(jsonPath("$[1].name").value("Серебро"));
        }
        assertEquals(1, tags.findAllByIsDeletedFalseAndNameContainingIgnoreCaseOrderByNameAsc("Серебро").size());
    }
}
