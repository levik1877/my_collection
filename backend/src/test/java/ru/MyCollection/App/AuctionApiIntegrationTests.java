package ru.MyCollection.App;

import java.util.ArrayList;
import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.security.core.userdetails.User;

import org.junit.jupiter.api.Test;
import static org.hamcrest.Matchers.nullValue;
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
class AuctionApiIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired RoleRepository roles;
    @Autowired JwtTokenUtils tokens;
    @Autowired CollectionRepository collections;
    @Autowired ItemRepository items;
    @Autowired CollectionAuctionRepository collectionAuctions;
    @Autowired ItemAuctionRepository itemAuctions;
    private UserEntity user() {
        String name = "u" + UUID.randomUUID().toString().replace("-", "");
        return users.save(new UserEntity(null, List.of(), name, "hash", name + "@test.invalid",
                null, LocalDate.now(), null, null, false));
    }

    private String token(UserEntity user) {
        return "Bearer " + tokens.generateToken(User
                .withUsername(user.getUsername()).password("unused").roles("USER").build());
    }


    @Test
    void auctionsValidateOwnershipModerationBidsAndSoftDeletion() throws Exception {
        var owner = user();
        var bidder = user();
        var moderator = user();
        moderator.setRoles(List.of(roles.findByName("ROLE_MODERATOR")
                .orElseGet(() -> roles.save(new RoleEntity(null, "ROLE_MODERATOR", false)))));
        users.save(moderator);
        var collection = collections.save(new CollectionEntity(null, owner, "Auction collection", null, null,
                VisibilityStatus.PUBLIC, CollectionStatus.PENDING, LocalDate.now(), null, List.of(), 0L, false));
        var item = items.save(new ItemEntity(null, collection, owner, "Auction item", null, VisibilityStatus.PUBLIC,
                ItemStatus.PENDING, OffsetDateTime.now(), null, List.of(), List.of(), 0L, false));
        for (String kind : List.of("collection", "item")) {
            String route = "/auctions/" + kind + "s";
            Long objectId = kind.equals("collection") ? collection.getId() : item.getId();
            String request = "{\"" + kind + "Id\":" + objectId + ",\"startingPrice\":100,\"bidStep\":10,\"startsAt\":\""
                    + OffsetDateTime.now().plusHours(1) + "\",\"endsAt\":\"" + OffsetDateTime.now().plusHours(2) + "\"}";
            mvc.perform(post(route).header("Authorization", token(bidder)).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isForbidden());
            mvc.perform(post(route).header("Authorization", token(owner)).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"));
            Long id = kind.equals("collection") ? collectionAuctions.findAllByCollectionIdAndIsDeletedFalse(objectId).getFirst().getId()
                    : itemAuctions.findAllByItemIdAndIsDeletedFalse(objectId).getFirst().getId();
            mvc.perform(post(route).header("Authorization", token(owner)).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isConflict());
            mvc.perform(get(route + "/" + id)).andExpect(status().isNotFound());
            mvc.perform(put(route + "/" + id + "/review").header("Authorization", token(owner))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                    .andExpect(status().isForbidden());
            mvc.perform(put(route + "/" + id + "/review").header("Authorization", token(moderator))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
                    .andExpect(status().isOk());
            mvc.perform(post(route + "/" + id + "/bids").header("Authorization", token(bidder))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":100}"))
                    .andExpect(status().isConflict());
            if (kind.equals("collection")) {
                var auction = collectionAuctions.findById(id).orElseThrow();
                auction.setStartsAt(OffsetDateTime.now().minusMinutes(1));
                collectionAuctions.save(auction);
            } else {
                var auction = itemAuctions.findById(id).orElseThrow();
                auction.setStartsAt(OffsetDateTime.now().minusMinutes(1));
                itemAuctions.save(auction);
            }
            mvc.perform(post(route + "/" + id + "/bids").header("Authorization", token(owner))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":100}"))
                    .andExpect(status().isForbidden());
            mvc.perform(post(route + "/" + id + "/bids").header("Authorization", token(bidder))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":100}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.userId").value(bidder.getId()));
            mvc.perform(post(route + "/" + id + "/bids").header("Authorization", token(bidder))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":105}"))
                    .andExpect(status().isBadRequest());
            try (var executor = Executors.newFixedThreadPool(2)) {
                var start = new CountDownLatch(1);
                var results = new ArrayList<Future<Integer>>();
                String authorization = token(bidder);
                for (int i = 0; i < 2; i++) {
                    results.add(executor.submit(() -> {
                        start.await();
                        return mvc.perform(post(route + "/" + id + "/bids").header("Authorization", authorization)
                                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":110}"))
                                .andReturn().getResponse().getStatus();
                    }));
                }
                start.countDown();
                var statuses = new ArrayList<Integer>();
                for (var result : results) statuses.add(result.get(20, TimeUnit.SECONDS));
                Collections.sort(statuses);
                assertEquals(List.of(201, 400), statuses);
            }
            mvc.perform(get(route + "/" + id)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.currentPrice").value(110)).andExpect(jsonPath("$.bids.length()").value(2));
            mvc.perform(delete(route + "/" + id).header("Authorization", token(owner))).andExpect(status().isConflict());
            if (kind.equals("collection")) {
                var auction = collectionAuctions.findById(id).orElseThrow();
                auction.setEndsAt(OffsetDateTime.now().minusSeconds(1));
                collectionAuctions.save(auction);
            } else {
                var auction = itemAuctions.findById(id).orElseThrow();
                auction.setEndsAt(OffsetDateTime.now().minusSeconds(1));
                itemAuctions.save(auction);
            }
            mvc.perform(post(route + "/" + id + "/bids").header("Authorization", token(bidder))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":110}"))
                    .andExpect(status().isConflict());
            mvc.perform(get(route + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FINISHED"));
            mvc.perform(post(route).header("Authorization", token(owner)).contentType(MediaType.APPLICATION_JSON).content(request))
                    .andExpect(status().isCreated());
            Long nextId = kind.equals("collection") ? collectionAuctions.findAllByCollectionIdAndIsDeletedFalse(objectId).stream().map(CollectionAuctionEntity::getId).max(Long::compareTo).orElseThrow()
                    : itemAuctions.findAllByItemIdAndIsDeletedFalse(objectId).stream().map(ItemAuctionEntity::getId).max(Long::compareTo).orElseThrow();
            mvc.perform(delete(route + "/" + nextId).header("Authorization", token(owner)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.isDeleted").value(true));
            mvc.perform(get(route + "/" + nextId).header("Authorization", token(owner))).andExpect(status().isNotFound());
        }
    }
}
