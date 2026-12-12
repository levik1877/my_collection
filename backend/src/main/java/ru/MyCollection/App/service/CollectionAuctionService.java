package ru.MyCollection.App.service;

import lombok.RequiredArgsConstructor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.model.*;
import ru.MyCollection.App.model.entityEnums.*;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.repository.CollectionAuctionRepository;
import ru.MyCollection.App.repository.CollectionAuctionBidRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
@Service
@RequiredArgsConstructor
@Transactional
public class CollectionAuctionService {
    private final CollectionAuctionRepository repository;
    private final CollectionAuctionBidRepository bidRepository;
    private final CollectionService objectService;
    private final UserService userService;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<CollectionAuctionDto> findAll(String username) {
        var user = username == null ? null : userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(a -> canRead(a, user)).map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CollectionAuctionDto getById(Long id, String username) {
        var entity = repository.findByIdAndIsDeletedFalse(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var user = username == null ? null : userService.getActiveUser(username);
        if (!canRead(entity, user)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return toDto(entity);
    }

    @PreAuthorize("isAuthenticated()")
    public CollectionAuctionDto create(CollectionAuctionDto request, String username) {
        var user = userService.getActiveUser(username);
        var linked = objectService.findById(request.getCollectionId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        entityManager.refresh(linked, LockModeType.PESSIMISTIC_WRITE);
        if (Boolean.TRUE.equals(linked.getIsDeleted())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!linked.getOwner().getId().equals(user.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        validate(request);
        if (repository.findAllByCollectionIdAndIsDeletedFalse(linked.getId()).stream().anyMatch(a ->
                Set.of(AuctionStatus.PENDING, AuctionStatus.APPROVED, AuctionStatus.ACTIVE).contains(effectiveStatus(a)))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An unfinished auction already exists");
        }
        return toDto(repository.save(new CollectionAuctionEntity(null, linked, request.getStartingPrice(), request.getBidStep(),
                AuctionStatus.PENDING, request.getStartsAt(), request.getEndsAt(), OffsetDateTime.now(), null, false, new ArrayList<>())));
    }

    @PreAuthorize("isAuthenticated()")
    public CollectionAuctionDto updateById(Long id, CollectionAuctionDto request, String username) {
        var entity = locked(id);
        requireOwner(entity, username);
        if (!entity.getCollection().getId().equals(request.getCollectionId())) throw new IllegalArgumentException("Related object cannot be changed");
        if (!Set.of(AuctionStatus.PENDING, AuctionStatus.REJECTED).contains(effectiveStatus(entity)) || !entity.getBids().isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an unapproved auction without bids can be edited");
        validate(request);
        return toDto(repository.save(new CollectionAuctionEntity(entity.getId(), entity.getCollection(), request.getStartingPrice(), request.getBidStep(),
                AuctionStatus.PENDING, request.getStartsAt(), request.getEndsAt(), entity.getCreatedAt(), OffsetDateTime.now(), false, entity.getBids())));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public CollectionAuctionDto review(Long id, AuctionReviewDto request) {
        var entity = locked(id);
        if (entity.getStatus() != AuctionStatus.PENDING) throw new ResponseStatusException(HttpStatus.CONFLICT, "Auction is not pending");
        if (request.getStatus() != AuctionStatus.APPROVED && request.getStatus() != AuctionStatus.REJECTED)
            throw new IllegalArgumentException("Only APPROVED or REJECTED is allowed");
        if (request.getStatus() == AuctionStatus.APPROVED && (!publicObject(entity) || !entity.getEndsAt().isAfter(OffsetDateTime.now())))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Auction has ended or object is not public");
        entity.setStatus(request.getStatus());
        entity.setUpdatedAt(OffsetDateTime.now());
        return toDto(repository.save(entity));
    }

    @PreAuthorize("isAuthenticated()")
    public CollectionAuctionBidDto placeBid(Long id, CreateAuctionBidDto request, String username) {
        var entity = locked(id);
        var user = userService.getActiveUser(username);
        if (entity.getCollection().getOwner().getId().equals(user.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot bid on your own auction");
        if (!publicObject(entity) || effectiveStatus(entity) != AuctionStatus.ACTIVE)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Auction is not active");
        var minimum = entity.getBids().isEmpty() ? entity.getStartingPrice() : currentPrice(entity).add(entity.getBidStep());
        if (request.getAmount() == null || request.getAmount().compareTo(minimum) < 0 || request.getAmount().scale() > 2 || request.getAmount().precision() > 19)
            throw new IllegalArgumentException("Bid is below the minimum or has invalid precision");
        var bid = bidRepository.save(new CollectionAuctionBidEntity(null, user, request.getAmount(), OffsetDateTime.now(), false));
        entity.getBids().add(bid);
        entity.setStatus(AuctionStatus.ACTIVE);
        entity.setUpdatedAt(OffsetDateTime.now());
        repository.save(entity);
        return bidDto(bid);
    }

    @PreAuthorize("isAuthenticated()")
    public CollectionAuctionDto deleteById(Long id, String username) {
        var entity = locked(id);
        requireOwner(entity, username);
        if (!entity.getBids().isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Auction with bids cannot be deleted");
        entity.setStatus(AuctionStatus.CANCELLED);
        entity.setIsDeleted(true);
        entity.setUpdatedAt(OffsetDateTime.now());
        return toDto(repository.save(entity));
    }

    private CollectionAuctionEntity locked(Long id) {
        return repository.findByIdForUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private void requireOwner(CollectionAuctionEntity entity, String username) {
        if (!entity.getCollection().getOwner().getId().equals(userService.getActiveUser(username).getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    private void validate(CollectionAuctionDto request) {
        if (request.getStartingPrice() == null || request.getStartingPrice().signum() <= 0 ||
                request.getBidStep() == null || request.getBidStep().signum() <= 0 || request.getStartsAt() == null ||
                request.getEndsAt() == null || !request.getStartsAt().isAfter(OffsetDateTime.now()) || !request.getEndsAt().isAfter(request.getStartsAt()))
            throw new IllegalArgumentException("Positive prices and a future valid auction interval are required");
    }
    private boolean canRead(CollectionAuctionEntity entity, UserEntity user) {
        if (user != null && (entity.getCollection().getOwner().getId().equals(user.getId()) || user.getRoles().stream().anyMatch(r ->
                !Boolean.TRUE.equals(r.getIsDeleted()) && Set.of("ROLE_ADMIN", "ROLE_MODERATOR").contains(r.getName())))) return true;
        return publicObject(entity) && Set.of(AuctionStatus.APPROVED, AuctionStatus.ACTIVE, AuctionStatus.FINISHED).contains(effectiveStatus(entity));
    }
    private boolean publicObject(CollectionAuctionEntity entity) {
        var object = entity.getCollection();
        return !Boolean.TRUE.equals(object.getIsDeleted()) && !Boolean.TRUE.equals(object.getOwner().getIsDeleted()) && object.getVisibility() == VisibilityStatus.PUBLIC;
    }
    private AuctionStatus effectiveStatus(CollectionAuctionEntity entity) {
        if (entity.getStatus() == AuctionStatus.APPROVED || entity.getStatus() == AuctionStatus.ACTIVE) {
            var now = OffsetDateTime.now();
            if (!now.isBefore(entity.getEndsAt())) return AuctionStatus.FINISHED;
            if (!now.isBefore(entity.getStartsAt())) return AuctionStatus.ACTIVE;
        }
        return entity.getStatus();
    }
    private BigDecimal currentPrice(CollectionAuctionEntity entity) {
        return entity.getBids().stream().map(CollectionAuctionBidEntity::getAmount).max(BigDecimal::compareTo).orElse(entity.getStartingPrice());
    }
    private CollectionAuctionBidDto bidDto(CollectionAuctionBidEntity bid) {
        return new CollectionAuctionBidDto(bid.getId(), bid.getUser().getId(), bid.getAmount(), bid.getCreatedAt(), bid.getIsDeleted());
    }
    private CollectionAuctionDto toDto(CollectionAuctionEntity entity) {
        return new CollectionAuctionDto(entity.getId(), entity.getCollection().getId(), entity.getStartingPrice(), entity.getBidStep(), effectiveStatus(entity),
                entity.getStartsAt(), entity.getEndsAt(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.getIsDeleted(),
                entity.getBids().stream().sorted(Comparator.comparing(CollectionAuctionBidEntity::getAmount).reversed()).map(this::bidDto).toList(), currentPrice(entity));
    }
}
