package ru.MyCollection.App.controller;

import org.springframework.web.bind.annotation.RequestParam;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.MyCollection.App.dto.SalesDto;
import ru.MyCollection.App.service.SalesCollectionService;
import ru.MyCollection.App.service.SalesItemService;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequiredArgsConstructor
@RequestMapping("/sales")
public class SalesController {
    private final SalesCollectionService salesCollectionService;
    private final SalesItemService salesItemService;

    @GetMapping
    public ResponseEntity<List<SalesDto>> findAllApproved(@RequestParam(required = false) Long tagId) {
        var sales = Stream.concat(
                salesCollectionService.findApprovedAdvertisements().stream(),
                salesItemService.findApprovedAdvertisements().stream()
        ).filter(sale -> tagId == null || sale.getTags().stream().anyMatch(t -> tagId.equals(t.getId()))).sorted(Comparator.comparing(SalesDto::getCreatedAt).reversed()
                .thenComparing(SalesDto::getType)
                .thenComparing(SalesDto::getId, Comparator.reverseOrder())).toList();
        return ResponseEntity.status(HttpStatus.OK).body(sales);
    }
}
