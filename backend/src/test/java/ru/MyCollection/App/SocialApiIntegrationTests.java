package ru.MyCollection.App;

import java.util.ArrayList;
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
class SocialApiIntegrationTests {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired CommunityRepository communities;
    @Autowired PostRepository posts;
    @Autowired CommentRepository comments;
    @Autowired ProfileRepository profiles;
    @Autowired PostVoteRepository votes;
    @Autowired JwtTokenUtils tokens;
    @Autowired ProfileSubscriptionRepository subscriptions;
    @Autowired TransactionTemplate subscriptionTransactions;

    @Test
    void subscribesRestoresAndProtectsProfileSubscriptions() throws Exception {
        var subscriber = user();
        var owner = user();
        var profile = profiles.save(new ProfileEntity(null, owner, "Subscription target", null, null, null, 0,
                null, LocalDate.now(), false, community(owner, CommunityType.PERSONAL)));
        String body = "{\"profileId\":" + profile.getId() + "}";
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/profile-subscriptions").header("Authorization", token(subscriber))
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.userId").value(subscriber.getId()))
                    .andExpect(jsonPath("$.profile.userId").value(owner.getId()))
                    .andExpect(jsonPath("$.profile.publicName").value("Subscription target"))
                    .andExpect(jsonPath("$.profile.username").value(owner.getUsername()))
                    .andExpect(jsonPath("$.profile.avatarUrl").value(nullValue()))
                    .andExpect(jsonPath("$.profile.email").doesNotExist())
                    .andExpect(jsonPath("$.subscribeAt").exists());
        }
        assertEquals(1L, profiles.findById(profile.getId()).orElseThrow().getSubscriberCount());
        mvc.perform(get("/users/" + owner.getId() + "/profile"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.subscriberCount").value(1))
                .andExpect(jsonPath("$.profileId").value(profile.getId()));
        mvc.perform(get("/profile-subscriptions").header("Authorization", token(subscriber)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].profileId").value(profile.getId()))
                .andExpect(jsonPath("$[0].profile.userId").value(owner.getId()))
                .andExpect(jsonPath("$[0].profile.username").value(owner.getUsername()));
        var subscription = subscriptionTransactions.execute(status ->
                subscriptions.findByUserIdAndProfileId(subscriber.getId(), profile.getId()).orElseThrow());
        assertEquals(1, subscriptions.findAllByUserIdAndIsDeletedFalse(subscriber.getId()).size());
        subscriptionTransactions.executeWithoutResult(status -> assertEquals(1,
                users.findById(subscriber.getId()).orElseThrow().getSubscribedProfiles().size()));
        mvc.perform(delete("/profile-subscriptions/" + subscription.getId()).header("Authorization", token(owner)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/profile-subscriptions/" + subscription.getId()).header("Authorization", token(subscriber)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.isDeleted").value(true));
        assertEquals(0L, profiles.findById(profile.getId()).orElseThrow().getSubscriberCount());
        subscriptionTransactions.executeWithoutResult(status -> assertEquals(0,
                users.findById(subscriber.getId()).orElseThrow().getSubscribedProfiles().size()));
        mvc.perform(post("/profile-subscriptions").header("Authorization", token(subscriber))
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(subscription.getId()))
                .andExpect(jsonPath("$.isDeleted").value(false));
        assertEquals(1L, profiles.findById(profile.getId()).orElseThrow().getSubscriberCount());
    }

    private UserEntity user() {
        String name = "u" + UUID.randomUUID().toString().replace("-", "");
        return users.save(new UserEntity(null, List.of(), name, "hash", name + "@test.invalid",
                null, LocalDate.now(), null, null, false));
    }

    private String token(UserEntity user) {
        return "Bearer " + tokens.generateToken(User
                .withUsername(user.getUsername()).password("unused").roles("USER").build());
    }

    private CommunityEntity community(UserEntity user, CommunityType type) {
        return communities.save(new CommunityEntity(null, "Community", null, false, type, user.getId()));
    }

    private PostEntity createPost(UserEntity user, CommunityEntity community, PostStatus status) {
        return posts.save(new PostEntity(null, user, community, "Title", "Body", OffsetDateTime.now(),
                0L, 0L, status, List.of(), false, List.of()));
    }

    private CommentEntity createComment(UserEntity user, PostEntity post, CommentEntity parent) {
        return comments.save(new CommentEntity(null, post, user, parent, "Reply", OffsetDateTime.now(),
                0L, 0L, false, List.of()));
    }

    @Test
    void searchesProfilesAndSavesCommunityTags() throws Exception {
        var owner = user();
        var wall = community(owner, CommunityType.PERSONAL);
        profiles.save(new ProfileEntity(null, owner, "Searchable profile", null, null, null, 17,
                "About", LocalDate.now(), false, wall));
        mvc.perform(get("/users/profiles").param("search", owner.getUsername()).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].reputation").value(17))
                .andExpect(jsonPath("$.content[0].userId").value(owner.getId()))
                .andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(get("/posts").param("tagId", "999999999"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
        mvc.perform(get("/communities").param("tagId", "999999999"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        var post = createPost(owner, wall, PostStatus.APPROVED);
        mvc.perform(post("/post-reports").header("Authorization", token(owner))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"post\":{\"id\":" + post.getId() + "},\"message\":\"Own post\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void replacesCancelsAndRemembersVotes() throws Exception {
        var author = user();
        var viewer = user();
        var post = createPost(author, community(author, CommunityType.COMMUNITY), PostStatus.APPROVED);
        for (int value : new int[]{1, 1, -1, 0, 1}) {
            mvc.perform(put("/posts/" + post.getId() + "/vote").header("Authorization", token(viewer))
                    .contentType(MediaType.APPLICATION_JSON).content("{\"value\":" + value + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.upvoteCount").value(value == 1 ? 1 : 0))
                    .andExpect(jsonPath("$.downvoteCount").value(value == -1 ? 1 : 0))
                    .andExpect(jsonPath("$.score").value(value))
                    .andExpect(jsonPath("$.myVote").value(value));
        }
        mvc.perform(get("/posts/" + post.getId()).header("Authorization", token(viewer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.myVote").value(1));
        mvc.perform(get("/posts/" + post.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.myVote").value(0))
                .andExpect(jsonPath("$.author.email").doesNotExist());
        mvc.perform(put("/posts/" + post.getId() + "/vote").header("Authorization", token(viewer))
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":2}")).andExpect(status().isBadRequest());
        mvc.perform(put("/posts/" + post.getId() + "/vote")
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":1}"))
                .andExpect(status().isUnauthorized());
        assertEquals(1, votes.countByTargetIdAndValueAndIsDeletedFalse(post.getId(), 1));
    }

    @Test
    void guestFeedFiltersDraftsAndPaginates() throws Exception {
        var user = user();
        var community = community(user, CommunityType.COMMUNITY);
        var top = createPost(user, community, PostStatus.APPROVED);
        createPost(user, community, PostStatus.APPROVED);
        var draft = createPost(user, community, PostStatus.PENDING);
        mvc.perform(put("/posts/" + top.getId() + "/vote").header("Authorization", token(user))
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":1}")).andExpect(status().isOk());
        mvc.perform(get("/posts").param("communityId", community.getId().toString()).param("sort", "top")
                .param("size", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(top.getId()))
                .andExpect(jsonPath("$.hasNext").value(true));
        mvc.perform(get("/posts").param("communityId", community.getId().toString()).param("page", "1")
                .param("size", "1")).andExpect(status().isOk()).andExpect(jsonPath("$.hasNext").value(false));
        mvc.perform(get("/posts/" + draft.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/posts").param("size", "101")).andExpect(status().isBadRequest());
    }

    @Test
    void createsOwnedCommunityAndProtectsPersonalWall() throws Exception {
        var owner = user();
        var stranger = user();
        var wall = community(owner, CommunityType.PERSONAL);
        mvc.perform(post("/communities").header("Authorization", token(stranger))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New\",\"type\":\"PERSONAL\",\"ownerId\":" + owner.getId() + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("COMMUNITY"))
                .andExpect(jsonPath("$.ownerId").value(stranger.getId()));
        mvc.perform(get("/communities/" + wall.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("PERSONAL"));
        String body = "{\"title\":\"Title\",\"body\":\"Body\",\"community\":{\"id\":" + wall.getId() + "}}";
        mvc.perform(post("/posts").header("Authorization", token(stranger))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/posts").header("Authorization", token(owner))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
    }

    @Test
    void serializesConcurrentVotesWithoutDuplicates() throws Exception {
        var owner = user();
        var second = user();
        var post = createPost(owner, community(owner, CommunityType.COMMUNITY), PostStatus.APPROVED);
        var ready = new CountDownLatch(4);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Future<?>>();
            for (int i = 0; i < 4; i++) {
                var auth = token(i % 2 == 0 ? owner : second);
                tasks.add(executor.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    mvc.perform(put("/posts/" + post.getId() + "/vote").header("Authorization", auth)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"value\":1}"))
                            .andExpect(status().isOk());
                    return null;
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            for (var task : tasks) {
                task.get(20, TimeUnit.SECONDS);
            }
        }
        assertEquals(2, votes.countByTargetIdAndValueAndIsDeletedFalse(post.getId(), 1));
        mvc.perform(get("/posts/" + post.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.upvoteCount").value(2));
    }

    @Test
    void createsPersonalCommunityWithProfile() throws Exception {
        var owner = user();
        mvc.perform(post("/registration/profile").header("Authorization", token(owner))
                .contentType(MediaType.APPLICATION_JSON).content("{\"publicName\":\"My wall\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.communityId").isNumber());
        var profile = profiles.findFirstByOwnerIdAndIsDeletedFalseOrderByIdDesc(owner.getId()).orElseThrow();
        // Inspect through the public endpoint so lazy relations are resolved inside a transaction.
        mvc.perform(get("/users/" + owner.getId() + "/profile")).andExpect(status().isOk())
                .andExpect(jsonPath("$.communityId").isNumber());
        var wall = communities.findAll().stream()
                .filter(value -> owner.getId().equals(value.getOwnerId())).findFirst().orElseThrow();
        assertEquals(CommunityType.PERSONAL, wall.getType());
        mvc.perform(post("/registration/profile").header("Authorization", token(owner))
                .contentType(MediaType.APPLICATION_JSON).content("{\"publicName\":\"Duplicate\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void returnsPublicProfileAuthorAndCommentBranches() throws Exception {
        var owner = user();
        var wall = community(owner, CommunityType.PERSONAL);
        profiles.save(new ProfileEntity(null, owner, "Public name", null, null, null, 0,
                "About", LocalDate.now(), false, wall));
        var post = createPost(owner, wall, PostStatus.APPROVED);
        var root = createComment(owner, post, null);
        var reply = createComment(owner, post, root);
        mvc.perform(get("/users/" + owner.getId() + "/profile")).andExpect(status().isOk())
                .andExpect(jsonPath("$.communityId").value(wall.getId()))
                .andExpect(jsonPath("$.publicName").value("Public name"))
                .andExpect(jsonPath("$.email").doesNotExist()).andExpect(jsonPath("$.isDeleted").doesNotExist());
        mvc.perform(get("/posts/" + post.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.author.publicName").value("Public name"))
                .andExpect(jsonPath("$.commentCount").value(2));
        mvc.perform(get("/comments").param("postId", post.getId().toString())).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].replyCount").value(1));
        mvc.perform(get("/comments").param("postId", post.getId().toString()).param("parentId", root.getId().toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].parentId").value(root.getId()));
        mvc.perform(put("/comments/" + reply.getId() + "/vote").header("Authorization", token(owner))
                .contentType(MediaType.APPLICATION_JSON).content("{\"value\":-1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.score").value(-1));
        mvc.perform(get("/comments/" + reply.getId()).header("Authorization", token(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.myVote").value(-1));
    }
}
