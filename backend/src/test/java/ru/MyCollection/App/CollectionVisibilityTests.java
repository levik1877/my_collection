package ru.MyCollection.App;

import org.junit.jupiter.api.Test;
import ru.MyCollection.App.dto.CollectionDto;
import ru.MyCollection.App.model.UserEntity;
import ru.MyCollection.App.model.entityEnums.CollectionStatus;
import ru.MyCollection.App.model.entityEnums.VisibilityStatus;
import ru.MyCollection.App.service.CollectionService;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionVisibilityTests {
    @Test
    void publicCollectionsAreReadableByGuestsAndOtherUsers() {
        var service = new CollectionService(null, null, null, null, null);
        var collection = mock(CollectionDto.class);
        var owner = mock(UserEntity.class);
        var visitor = mock(UserEntity.class);
        when(owner.getId()).thenReturn(1L);
        when(visitor.getId()).thenReturn(2L);
        when(collection.getOwner()).thenReturn(owner);
        when(collection.getVisibility()).thenReturn(VisibilityStatus.PUBLIC);
        for (var status : new CollectionStatus[]{CollectionStatus.PENDING, CollectionStatus.APPROVED}) {
            when(collection.getStatus()).thenReturn(status);
            assertTrue(service.canRead(collection, null));
            assertTrue(service.canRead(collection, visitor));
        }
        when(collection.getStatus()).thenReturn(CollectionStatus.BLOCKED);
        assertFalse(service.canRead(collection, null));
        assertFalse(service.canRead(collection, visitor));
        when(collection.getStatus()).thenReturn(CollectionStatus.APPROVED);
        when(collection.getVisibility()).thenReturn(VisibilityStatus.PRIVATE);
        assertFalse(service.canRead(collection, null));
        assertFalse(service.canRead(collection, visitor));
        assertTrue(service.canRead(collection, owner));
    }
}
