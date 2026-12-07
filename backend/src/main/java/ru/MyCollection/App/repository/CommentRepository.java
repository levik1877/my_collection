package ru.MyCollection.App.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.MyCollection.App.model.CommentEntity;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from CommentEntity e where e.id = :id")
    java.util.Optional<CommentEntity> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);
    long countByPostIdAndIsDeletedFalseAndAuthorIsDeletedFalse(Long postId);
    long countByParentIdAndIsDeletedFalseAndAuthorIsDeletedFalse(Long parentId);

    @org.springframework.data.jpa.repository.Query("""
            select c from CommentEntity c join c.post p
            where c.isDeleted = false and c.author.isDeleted = false and
            p.isDeleted = false and p.author.isDeleted = false and p.community.isDeleted = false
            and (:postId is null or p.id = :postId)
            and ((:parentId is null and c.parent is null) or c.parent.id = :parentId)
            order by c.createdAt asc, c.id asc
            """)
    org.springframework.data.domain.Slice<CommentEntity> findFeed(
            Long postId, Long parentId, 
            org.springframework.data.domain.Pageable pageable);
}

