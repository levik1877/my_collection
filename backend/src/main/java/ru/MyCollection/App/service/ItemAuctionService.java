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
import ru.MyCollection.App.repository.ItemAuctionRepository;
import ru.MyCollection.App.repository.ItemAuctionBidRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
@Service
@RequiredArgsConstructor
@Transactional
public class ItemAuctionService {
    private final ItemAuctionRepository repository;
    private final ItemAuctionBidRepository bidRepository;
    private final ItemService objectService;
    private final UserService userService;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<ItemAuctionDto> findAll(String username) {
        var user = username == null ? null : userService.getActiveUser(username);
        return repository.findAllByIsDeletedFalse().stream()
                .filter(a -> canRead(a, user)).map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ItemAuctionDto getById(Long id, String username) {
        var entity = repository.findByIdAndIsDeletedFalse(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var user = username == null ? null : userService.getActiveUser(username);
        if (!canRead(entity, user)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return toDto(entity);
    }

    @PreAuthorize("isAuthenticated()")
    public ItemAuctionDto create(ItemAuctionDto request, String username) {
        var user = userService.getActiveUser(username);
        var linked = objectService.findById(request.getItemId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        entityManager.refresh(linked, LockModeType.PESSIMISTIC_WRITE);
        if (Boolean.TRUE.equals(linked.getIsDeleted())) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if (!linked.getUser().getId().equals(user.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        validate(request);
        if (repository.findAllByItemIdAndIsDeletedFalse(linked.getId()).stream().anyMatch(a ->
                Set.of(AuctionStatus.PENDING, AuctionStatus.APPROVED, AuctionStatus.ACTIVE).contains(effectiveStatus(a)))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An unfinished auction already exists");
        }
        return toDto(repository.save(new ItemAuctionEntity(null, linked, request.getStartingPrice(), request.getBidStep(),
                AuctionStatus.PENDING, request.getStartsAt(), request.getEndsAt(), OffsetDateTime.now(), null, false, new ArrayList<>())));
    }

    @PreAuthorize("isAuthenticated()")
    public ItemAuctionDto updateById(Long id, ItemAuctionDto request, String username) {
        var entity = locked(id);
        requireOwner(entity, username);
        if (!entity.getItem().getId().equals(request.getItemId())) throw new IllegalArgumentException("Related object cannot be changed");
        if (!Set.of(AuctionStatus.PENDING, AuctionStatus.REJECTED).contains(effectiveStatus(entity)) || !entity.getBids().isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an unapproved auction without bids can be edited");
        validate(request);
        return toDto(repository.save(new ItemAuctionEntity(entity.getId(), entity.getItem(), request.getStartingPrice(), request.getBidStep(),
                AuctionStatus.PENDING, request.getStartsAt(), request.getEndsAt(), entity.getCreatedAt(), OffsetDateTime.now(), false, entity.getBids())));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ItemAuctionDto review(Long id, AuctionReviewDto request) {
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
    public ItemAuctionBidDto placeBid(Long id, CreateAuctionBidDto request, String username) {
        var entity = locked(id);
        var user = userService.getActiveUser(username);
        if (entity.getItem().getUser().getId().equals(user.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot bid on your own auction");
        if (!publicObject(entity) || effectiveStatus(entity) != AuctionStatus.ACTIVE)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Auction is not active");
        var minimum = entity.getBids().isEmpty() ? entity.getStartingPrice() : currentPrice(entity).add(entity.getBidStep());
        if (request.getAmount() == null || request.getAmount().compareTo(minimum) < 0 || request.getAmount().scale() > 2 || request.getAmount().precision() > 19)
            throw new IllegalArgumentException("Bid is below the minimum or has invalid precision");
        var bid = bidRepository.save(new ItemAuctionBidEntity(null, user, request.getAmount(), OffsetDateTime.now(), false));
        entity.getBids().add(bid);
        entity.setStatus(AuctionStatus.ACTIVE);
        entity.setUpdatedAt(OffsetDateTime.now());
        repository.save(entity);
        return bidDto(bid);
    }

    @PreAuthorize("isAuthenticated()")
    public ItemAuctionDto deleteById(Long id, String username) {
        var entity = locked(id);
        requireOwner(entity, username);
        if (!entity.getBids().isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Auction with bids cannot be deleted");
        entity.setStatus(AuctionStatus.CANCELLED);
        entity.setIsDeleted(true);
        entity.setUpdatedAt(OffsetDateTime.now());
        return toDto(repository.save(entity));
    }

    private ItemAuctionEntity locked(Long id) {
        return repository.findByIdForUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
    private void requireOwner(ItemAuctionEntity entity, String username) {
        if (!entity.getItem().getUser().getId().equals(userService.getActiveUser(username).getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    private void validate(ItemAuctionDto request) {
        if (request.getStartingPrice() == null || request.getStartingPrice().signum() <= 0 ||
                request.getBidStep() == null || request.getBidStep().signum() <= 0 || request.getStartsAt() == null ||
                request.getEndsAt() == null || !request.getStartsAt().isAfter(OffsetDateTime.now()) || !request.getEndsAt().isAfter(request.getStartsAt()))
            throw new IllegalArgumentException("Positive prices and a future valid auction interval are required");
    }
    private boolean canRead(ItemAuctionEntity entity, UserEntity user) {
        if (user != null && (entity.getItem().getUser().getId().equals(user.getId()) || user.getRoles().stream().anyMatch(r ->
                !Boolean.TRUE.equals(r.getIsDeleted()) && Set.of("ROLE_ADMIN", "ROLE_MODERATOR").contains(r.getName())))) return true;
        return publicObject(entity) && Set.of(AuctionStatus.APPROVED, AuctionStatus.ACTIVE, AuctionStatus.FINISHED).contains(effectiveStatus(entity));
    }
    private boolean publicObject(ItemAuctionEntity entity) {
        var object = entity.getItem();
        return !Boolean.TRUE.equals(object.getIsDeleted()) && !Boolean.TRUE.equals(object.getUser().getIsDeleted()) && object.getVisibility() == VisibilityStatus.PUBLIC && !Boolean.TRUE.equals(object.getCollectionId().getIsDeleted()) && !Boolean.TRUE.equals(object.getCollectionId().getOwner().getIsDeleted()) && object.getCollectionId().getVisibility() == VisibilityStatus.PUBLIC;
    }
    private AuctionStatus effectiveStatus(ItemAuctionEntity entity) {
        if (entity.getStatus() == AuctionStatus.APPROVED || entity.getStatus() == AuctionStatus.ACTIVE) {
            var now = OffsetDateTime.now();
            if (!now.isBefore(entity.getEndsAt())) return AuctionStatus.FINISHED;
            if (!now.isBefore(entity.getStartsAt())) return AuctionStatus.ACTIVE;
        }
        return entity.getStatus();
    }
    private BigDecimal currentPrice(ItemAuctionEntity entity) {
        return entity.getBids().stream().map(ItemAuctionBidEntity::getAmount).max(BigDecimal::compareTo).orElse(entity.getStartingPrice());
    }
    private ItemAuctionBidDto bidDto(ItemAuctionBidEntity bid) {
        return new ItemAuctionBidDto(bid.getId(), bid.getUser().getId(), bid.getAmount(), bid.getCreatedAt(), bid.getIsDeleted());
    }
    private ItemAuctionDto toDto(ItemAuctionEntity entity) {
        return new ItemAuctionDto(entity.getId(), entity.getItem().getId(), entity.getStartingPrice(), entity.getBidStep(), effectiveStatus(entity),
                entity.getStartsAt(), entity.getEndsAt(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.getIsDeleted(),
                entity.getBids().stream().sorted(Comparator.comparing(ItemAuctionBidEntity::getAmount).reversed()).map(this::bidDto).toList(), currentPrice(entity));
    }
}
