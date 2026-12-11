package ru.MyCollection.App.repository;
import java.util.List;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;

import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.MyCollection.App.model.CommentEntity;

import java.util.Optional;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
    Optional<CommentEntity> findByIdAndIsDeletedFalse(Long id);
    List<CommentEntity> findAllByIsDeletedFalse();
    boolean existsByIdAndIsDeletedFalse(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from CommentEntity e where e.id = :id and e.isDeleted = false")
    Optional<CommentEntity> findLockedById(@Param("id") Long id);
    long countByPostIdAndIsDeletedFalseAndAuthorIsDeletedFalse(Long postId);
    long countByParentIdAndIsDeletedFalseAndAuthorIsDeletedFalse(Long parentId);

    @Query("""
            select c from CommentEntity c join c.post p
            where c.isDeleted = false and c.author.isDeleted = false and
            p.isDeleted = false and p.author.isDeleted = false and p.community.isDeleted = false
            and (:postId is null or p.id = :postId)
            and ((:parentId is null and c.parent is null) or c.parent.id = :parentId)
            order by c.createdAt asc, c.id asc
            """)
    Slice<CommentEntity> findFeed(
            Long postId, Long parentId, 
            Pageable pageable);
}

