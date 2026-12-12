package ru.MyCollection.App.service;

import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.model.*;
import java.util.*;

@Component
public class AdminTableRegistry {
    private final Map<String, Table> tables = new LinkedHashMap<>();
    public record Table(String name, Class<?> entity, List<String> fields, Set<String> readOnly, Set<String> required) {}

    public AdminTableRegistry() {
        register("ban", BanEntity.class, List.of("id", "user", "message", "time", "moderator", "bannedAt", "isDeleted", "status", "postReport", "commentReport"), Set.of("id", "bannedAt"), Set.of("user", "message", "moderator", "bannedAt", "isDeleted", "status"));
        register("city", CityEntity.class, List.of("id", "country", "name", "isDeleted"), Set.of("id"), Set.of("country", "name", "isDeleted"));
        register("collection", CollectionEntity.class, List.of("id", "owner", "name", "description", "coverFile", "visibility", "status", "createdAt", "updatedAt", "tags", "likeCount", "isDeleted"), Set.of("id", "createdAt", "updatedAt"), Set.of("owner", "name", "visibility", "status", "createdAt", "likeCount", "isDeleted"));
        register("collection_auction", CollectionAuctionEntity.class, List.of("id", "collection", "startingPrice", "bidStep", "status", "startsAt", "endsAt", "createdAt", "updatedAt", "isDeleted", "bids"), Set.of("id", "createdAt", "updatedAt"), Set.of("collection", "startingPrice", "bidStep", "status", "startsAt", "endsAt", "createdAt", "isDeleted"));
        register("collection_auction_bid", CollectionAuctionBidEntity.class, List.of("id", "user", "amount", "createdAt", "isDeleted"), Set.of("id", "createdAt"), Set.of("user", "amount", "createdAt", "isDeleted"));
        register("comment", CommentEntity.class, List.of("id", "post", "author", "parent", "body", "createdAt", "upvoteCount", "downvoteCount", "isDeleted", "media"), Set.of("id", "createdAt"), Set.of("post", "author", "body", "createdAt", "upvoteCount", "downvoteCount", "isDeleted"));
        register("comment_report", CommentReportEntity.class, List.of("id", "comment", "message", "status", "checkerModerator", "isDeleted", "author", "createdAt", "checkedAt"), Set.of("id", "author", "createdAt"), Set.of("comment", "message", "status", "isDeleted"));
        register("comment_vote", CommentVoteEntity.class, List.of("target", "user", "value", "isDeleted"), Set.of(), Set.of("target", "user", "value", "isDeleted"));
        register("community", CommunityEntity.class, List.of("id", "name", "description", "isDeleted", "type", "ownerId", "tags", "avatarFile"), Set.of("id"), Set.of("name", "isDeleted", "type"));
        register("country", CountryEntity.class, List.of("id", "name", "iconFile", "isDeleted"), Set.of("id"), Set.of("name", "isDeleted"));
        register("file_type", FileTypeEntity.class, List.of("id", "extension", "category", "isDeleted"), Set.of("id"), Set.of("extension", "category", "isDeleted"));
        register("item", ItemEntity.class, List.of("id", "collectionId", "user", "name", "description", "visibility", "status", "createdAt", "updatedAt", "tags", "images", "likeCount", "isDeleted"), Set.of("id", "createdAt", "updatedAt"), Set.of("collectionId", "user", "name", "visibility", "status", "createdAt", "likeCount", "isDeleted"));
        register("item_auction", ItemAuctionEntity.class, List.of("id", "item", "startingPrice", "bidStep", "status", "startsAt", "endsAt", "createdAt", "updatedAt", "isDeleted", "bids"), Set.of("id", "createdAt", "updatedAt"), Set.of("item", "startingPrice", "bidStep", "status", "startsAt", "endsAt", "createdAt", "isDeleted"));
        register("item_auction_bid", ItemAuctionBidEntity.class, List.of("id", "user", "amount", "createdAt", "isDeleted"), Set.of("id", "createdAt"), Set.of("user", "amount", "createdAt", "isDeleted"));
        register("location", LocationEntity.class, List.of("id", "country", "city", "isDeleted"), Set.of("id"), Set.of("country", "city", "isDeleted"));
        register("post", PostEntity.class, List.of("id", "author", "community", "title", "body", "createdAt", "upvoteCount", "downvoteCount", "status", "tags", "isDeleted", "media"), Set.of("id", "createdAt"), Set.of("author", "community", "title", "body", "createdAt", "upvoteCount", "downvoteCount", "status", "isDeleted"));
        register("post_report", PostReportEntity.class, List.of("id", "post", "message", "status", "checkerModerator", "isDeleted", "author", "createdAt", "checkedAt"), Set.of("id", "author", "createdAt"), Set.of("post", "message", "status", "isDeleted"));
        register("post_vote", PostVoteEntity.class, List.of("target", "user", "value", "isDeleted"), Set.of(), Set.of("target", "user", "value", "isDeleted"));
        register("profile", ProfileEntity.class, List.of("id", "owner", "publicName", "avatarFile", "coverFile", "location", "reputation", "description", "updateAt", "isDeleted", "community", "subscriberCount"), Set.of("id", "updateAt", "subscriberCount"), Set.of("owner", "publicName", "reputation", "isDeleted", "community", "subscriberCount"));
        register("profile_subscription", ProfileSubscriptionEntity.class, List.of("id", "user", "profile", "subscribeAt", "isDeleted"), Set.of("id"), Set.of("user", "profile", "subscribeAt", "isDeleted"));
        register("request_collection", RequestCollectionEntity.class, List.of("id", "salesCollection", "status", "checkerModerator", "isDeleted", "createAt", "checkedAt", "checkedMessage"), Set.of("id", "createAt"), Set.of("salesCollection", "status", "isDeleted", "createAt"));
        register("request_collection_auction", RequestCollectionAuctionEntity.class, List.of("id", "collectionAuction", "status", "checkerModerator", "isDeleted", "createAt", "checkedAt", "checkedMessage"), Set.of("id", "createAt"), Set.of("collectionAuction", "status", "isDeleted", "createAt"));
        register("request_item", RequestItemEntity.class, List.of("id", "salesItem", "status", "checkerModerator", "isDeleted", "createAt", "checkedAt", "checkedMessage"), Set.of("id", "createAt"), Set.of("salesItem", "status", "isDeleted", "createAt"));
        register("request_item_auction", RequestItemAuctionEntity.class, List.of("id", "itemAuction", "status", "checkerModerator", "isDeleted", "createAt", "checkedAt", "checkedMessage"), Set.of("id", "createAt"), Set.of("itemAuction", "status", "isDeleted", "createAt"));
        register("role", RoleEntity.class, List.of("id", "name", "isDeleted"), Set.of("id"), Set.of("name", "isDeleted"));
        register("sales_collection", SalesCollectionEntity.class, List.of("id", "collection", "price", "createdAt", "updatedAt", "status", "isDeleted", "location"), Set.of("id", "createdAt", "updatedAt"), Set.of("collection", "price", "createdAt", "status", "isDeleted"));
        register("sales_item", SalesItemEntity.class, List.of("id", "item", "price", "createdAt", "updatedAt", "status", "isDeleted", "location"), Set.of("id", "createdAt", "updatedAt"), Set.of("item", "price", "createdAt", "status", "isDeleted"));
        register("tag", TagEntity.class, List.of("id", "name", "isDeleted"), Set.of("id"), Set.of("name", "isDeleted"));
        register("uploaded_file", UploadedFileEntity.class, List.of("id", "uploader", "uri", "name", "type", "sizeByte", "createdAt", "isDeleted"), Set.of("id", "createdAt"), Set.of("uploader", "uri", "name", "type", "sizeByte", "createdAt", "isDeleted"));
        register("user", UserEntity.class, List.of("id", "roles", "username", "email", "emailVerifiedAt", "createdAt", "updateAt", "lastLoginAt", "isDeleted"), Set.of("id", "createdAt", "updateAt", "lastLoginAt"), Set.of("username", "email", "createdAt", "isDeleted"));
    }

    private void register(String name, Class<?> entity, List<String> fields, Set<String> readOnly, Set<String> required) {
        tables.put(name, new Table(name, entity, fields, readOnly, required));
    }

    public Table get(String name) {
        var table = tables.get(name);
        if (table == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown admin table");
        return table;
    }
}
