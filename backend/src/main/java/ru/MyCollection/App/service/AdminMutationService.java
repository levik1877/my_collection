package ru.MyCollection.App.service;

import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminMutationService {
    private final EntityManager entityManager;
    private final AdminEntityMapper mapper;
    private final ReputationService reputationService;
    private final BanService banService;

    public void lockBeforeCreate(Object entity) {
        if (vote(entity)) entityManager.refresh(mapper.read(entity, "target"), LockModeType.PESSIMISTIC_WRITE);
        if (entity instanceof ProfileSubscriptionEntity subscription)
            entityManager.refresh(subscription.getUser(), LockModeType.PESSIMISTIC_WRITE);
        if (request(entity)) entityManager.refresh(linkedRequest(entity), LockModeType.PESSIMISTIC_WRITE);
    }

    public void lock(Object entity) {
        lockBeforeCreate(entity);
        entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE);
    }

    public Map<String, Object> snapshot(Object entity) {
        var state = new HashMap<String, Object>();
        if (vote(entity)) state.put("value", mapper.deleted(entity) ? 0 : mapper.read(entity, "value"));
        if (entity instanceof ProfileSubscriptionEntity subscription) {
            state.put("profile", subscription.getProfile());
        }
        if (entity instanceof BanEntity ban) state.put("user", ban.getUser());
        return state;
    }

    public void validate(Object entity, boolean create) {
        if (vote(entity)) {
            int value = (Integer) mapper.read(entity, "value");
            if (value < -1 || value > 1) throw new IllegalArgumentException("Vote must be -1, 0 or 1");
        }
        for (String name : List.of("likeCount", "upvoteCount", "downvoteCount", "sizeByte")) {
            try {
                var value = mapper.read(entity, name);
                if (value instanceof Number number && number.longValue() < 0) throw new IllegalArgumentException(name + " must not be negative");
            } catch (IllegalArgumentException exception) {
                if (!exception.getMessage().startsWith("Unknown field:")) throw exception;
            }
        }
        if (entity instanceof SalesCollectionEntity sale && sale.getPrice().signum() < 0 ||
                entity instanceof SalesItemEntity itemSale && itemSale.getPrice().signum() < 0)
            throw new IllegalArgumentException("Price must not be negative");
        if (entity instanceof TagEntity tag && (tag.getName().isBlank() || tag.getName().contains("#")))
            throw new IllegalArgumentException("Tag name must not be blank or contain #");
        if (entity instanceof LocationEntity location && !location.getCity().getCountry().getId().equals(location.getCountry().getId()))
            throw new IllegalArgumentException("City does not belong to country");
        if (entity instanceof ProfileSubscriptionEntity subscription && subscription.getProfile().getOwner().getId().equals(subscription.getUser().getId()))
            throw new IllegalArgumentException("Cannot subscribe to your own profile");
        if (entity instanceof CommentEntity comment && comment.getParent() != null) {
            var seen = new HashSet<Long>();
            if (comment.getId() != null) seen.add(comment.getId());
            for (var parent = comment.getParent(); parent != null; parent = parent.getParent()) {
                if (!seen.add(parent.getId()) || !parent.getPost().getId().equals(comment.getPost().getId()))
                    throw new IllegalArgumentException("Invalid comment parent");
            }
        }
        if (entity instanceof CollectionAuctionEntity || entity instanceof ItemAuctionEntity) {
            var start = (OffsetDateTime) mapper.read(entity, "startsAt");
            var end = (OffsetDateTime) mapper.read(entity, "endsAt");
            if (!end.isAfter(start) || ((BigDecimal) mapper.read(entity, "startingPrice")).signum() <= 0 ||
                    ((BigDecimal) mapper.read(entity, "bidStep")).signum() <= 0)
                throw new IllegalArgumentException("Invalid auction interval or price");
        }
        if (entity instanceof CollectionAuctionBidEntity || entity instanceof ItemAuctionBidEntity) {
            if (((BigDecimal) mapper.read(entity, "amount")).signum() <= 0) throw new IllegalArgumentException("Bid must be positive");
        }
        if (request(entity)) {
            var linked = linkedRequest(entity);
            entityManager.lock(linked, LockModeType.PESSIMISTIC_WRITE);
            if (mapper.read(entity, "status") == RequestStatus.PENDING && !mapper.deleted(entity)) {
                String relation = requestRelation(entity);
                Long id = mapper.id(entity);
                long count = entityManager.createQuery("select count(r) from " + Hibernate.getClass(entity).getSimpleName() +
                        " r where r." + relation + ".id = :linked and r.status = :status and r.isDeleted = false and (:id is null or r.id <> :id)", Long.class)
                        .setParameter("linked", mapper.id(linked)).setParameter("status", RequestStatus.PENDING).setParameter("id", id).getSingleResult();
                if (count > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "A pending request already exists");
            }
        }
    }

    public void afterChange(Object entity, Map<String, Object> previous, boolean permanent) {
        if (vote(entity)) {
            var target = mapper.read(entity, "target");
            var user = (UserEntity) mapper.read(entity, "user");
            var author = (UserEntity) mapper.read(target, "author");
            int before = previous == null ? 0 : (Integer) previous.get("value");
            int after = permanent || mapper.deleted(entity) ? 0 : (Integer) mapper.read(entity, "value");
            if (!author.getId().equals(user.getId())) reputationService.change(author.getId(), after - before);
            String type = Hibernate.getClass(entity).getSimpleName();
            for (int value : List.of(1, -1)) {
                long count = entityManager.createQuery("select count(v) from " + type +
                        " v where v.target.id = :id and v.value = :value and v.isDeleted = false", Long.class)
                        .setParameter("id", mapper.id(target)).setParameter("value", value).getSingleResult();
                mapper.write(target, value == 1 ? "upvoteCount" : "downvoteCount", count);
            }
        }
        if (entity instanceof ProfileSubscriptionEntity subscription) {
            var profiles = new TreeMap<Long, ProfileEntity>();
            profiles.put(subscription.getProfile().getId(), subscription.getProfile());
            if (previous != null) {
                var old = (ProfileEntity) previous.get("profile");
                profiles.put(old.getId(), old);
            }
            for (var profile : profiles.values()) {
                entityManager.lock(profile, LockModeType.PESSIMISTIC_WRITE);
                long count = entityManager.createQuery("select count(s) from ProfileSubscriptionEntity s where s.profile.id = :id and s.isDeleted = false", Long.class)
                        .setParameter("id", profile.getId()).getSingleResult();
                entityManager.createQuery("update ProfileEntity p set p.subscriberCount = :count where p.id = :id")
                        .setParameter("count", count).setParameter("id", profile.getId()).executeUpdate();
                entityManager.refresh(profile);
            }
        }
        if (entity instanceof BanEntity ban) {
            if (!permanent && Boolean.TRUE.equals(ban.getIsDeleted())) ban.setStatus(BanStatus.UNBANNED);
            var users = new LinkedHashSet<UserEntity>();
            users.add(ban.getUser());
            if (previous != null) users.add((UserEntity) previous.get("user"));
            for (var user : users) if (!Boolean.TRUE.equals(user.getIsDeleted())) banService.checkLogin(user.getUsername());
        }
        if (request(entity) && !permanent) {
            var linked = linkedRequest(entity);
            var status = (RequestStatus) mapper.read(entity, "status");
            if (!mapper.deleted(entity)) {
                if (linked instanceof CollectionAuctionEntity || linked instanceof ItemAuctionEntity) {
                    var existing = (AuctionStatus) mapper.read(linked, "status");
                    if (existing == AuctionStatus.ACTIVE || existing == AuctionStatus.FINISHED)
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot change moderation of an active or finished auction");
                    mapper.write(linked, "status", AuctionStatus.valueOf(status.name()));
                } else mapper.write(linked, "status", SalesStatus.valueOf(status.name()));
                mapper.write(linked, "updatedAt", OffsetDateTime.now());
            }
        }
        entityManager.flush();
    }

    private boolean vote(Object entity) { return entity instanceof PostVoteEntity || entity instanceof CommentVoteEntity; }
    private boolean request(Object entity) {
        return entity instanceof RequestCollectionEntity || entity instanceof RequestItemEntity ||
                entity instanceof RequestCollectionAuctionEntity || entity instanceof RequestItemAuctionEntity;
    }
    private String requestRelation(Object entity) {
        if (entity instanceof RequestCollectionEntity) return "salesCollection";
        if (entity instanceof RequestItemEntity) return "salesItem";
        if (entity instanceof RequestCollectionAuctionEntity) return "collectionAuction";
        return "itemAuction";
    }
    private Object linkedRequest(Object entity) { return mapper.read(entity, requestRelation(entity)); }
}
