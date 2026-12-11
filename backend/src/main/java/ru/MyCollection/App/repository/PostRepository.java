package ru.MyCollection.App.repository;
import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.MyCollection.App.model.PostEntity;

import java.util.Optional;

public interface PostRepository extends JpaRepository<PostEntity, Long> {
    Optional<PostEntity> findByIdAndIsDeletedFalse(Long id);
    List<PostEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from PostEntity e where e.id = :id and e.isDeleted = false")
    Optional<PostEntity> findLockedById(@Param("id") Long id);


    @Query("""
            select p from PostEntity p
            where
            p.isDeleted = false and p.author.isDeleted = false and p.community.isDeleted = false
            and (:communityId is null or p.community.id = :communityId)
            and (:tagId is null or exists (select t.id from p.tags t where t.id = :tagId and t.isDeleted = false))
            order by case when :sort = 'top' then p.upvoteCount - p.downvoteCount else 0 end desc,
                     p.createdAt desc, p.id desc
            """)
    Slice<PostEntity> findFeed(
            Long communityId, Long tagId, String sort,
            Pageable pageable);
}

