package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.PostEntity;

public interface PostRepository extends JpaRepository<PostEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from PostEntity e where e.id = :id")
    java.util.Optional<PostEntity> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);


    @org.springframework.data.jpa.repository.Query("""
            select p from PostEntity p
            where
            p.isDeleted = false and p.author.isDeleted = false and p.community.isDeleted = false
            and (:communityId is null or p.community.id = :communityId)
            order by case when :sort = 'top' then p.upvoteCount - p.downvoteCount else 0 end desc,
                     p.createdAt desc, p.id desc
            """)
    org.springframework.data.domain.Slice<PostEntity> findFeed(
            Long communityId, String sort, 
            org.springframework.data.domain.Pageable pageable);
}

