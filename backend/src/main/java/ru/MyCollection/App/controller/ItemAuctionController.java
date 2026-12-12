package ru.MyCollection.App.controller;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import ru.MyCollection.App.service.ItemAuctionService;
import ru.MyCollection.App.dto.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auctions/items")
public class ItemAuctionController {
    private final ItemAuctionService service;

    @GetMapping
    public ResponseEntity<List<ItemAuctionDto>> findAll(Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.findAll(principal == null ? null : principal.getName()));
    }
    @GetMapping("/{id}")
    public ResponseEntity<ItemAuctionDto> getById(@PathVariable Long id, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getById(id, principal == null ? null : principal.getName()));
    }
    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ItemAuctionDto> create(@Valid @RequestBody ItemAuctionDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, principal.getName()));
    }
    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ItemAuctionDto> update(@PathVariable Long id,
    @Valid @RequestBody ItemAuctionDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateById(id, request, principal.getName()));
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ItemAuctionDto> delete(@PathVariable Long id, Principal principal) {
        return ResponseEntity.status(HttpStatus.OK).body(service.deleteById(id, principal.getName()));
    }
    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
    public ResponseEntity<ItemAuctionDto> review(@PathVariable Long id,
    @Valid @RequestBody AuctionReviewDto request) {
        return ResponseEntity.status(HttpStatus.OK).body(service.review(id, request));
    }
    @PostMapping("/{id}/bids")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ItemAuctionBidDto> bid(@PathVariable Long id,
    @Valid @RequestBody CreateAuctionBidDto request, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeBid(id, request, principal.getName()));
    }
}
