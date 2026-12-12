package ru.MyCollection.App.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.MyCollection.App.dto.*;
import ru.MyCollection.App.model.TagEntity;
import ru.MyCollection.App.repository.TagRepository;
import java.util.*;

@Service
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class TagSuggestionService {
    private final GigaChatService gigaChatService;
    private final TagRepository repository;
    private final TransactionTemplate transactions;
    private final Map<String, Long> lastRequests = new HashMap<>();

    public List<TagDto> suggest(TagSuggestionDto request, String username) {
        synchronized (lastRequests) {
            long now = System.currentTimeMillis();
            lastRequests.entrySet().removeIf(entry -> entry.getValue() < now - 10000);
            if (lastRequests.containsKey(username)) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Wait before generating tags again");
            lastRequests.put(username, now);
        }
        var names = gigaChatService.suggest(request);
        return saveTags(names);
    }

    private synchronized List<TagDto> saveTags(List<String> names) {
        return transactions.execute(status -> names.stream().map(name -> {
            var existing = repository.findFirstByNameIgnoreCaseOrderByIdAsc(name);
            if (existing.isPresent() && Boolean.TRUE.equals(existing.get().getIsDeleted())) return null;
            var entity = existing.orElseGet(() -> repository.save(new TagEntity(null, name, false)));
            return new TagDto(entity.getId(), entity.getName(), false);
        }).filter(Objects::nonNull).toList());
    }
}
