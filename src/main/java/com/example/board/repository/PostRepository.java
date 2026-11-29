package com.example.board.repository;

import com.example.board.entity.Post;
import com.example.board.enums.PostType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {
    @EntityGraph(attributePaths = {"author", "category"})
    @Query("""
            select p from Post p
            where (:categoryId is null or p.category.id = :categoryId)
              and (:type is null or p.postType = :type)
              and (lower(p.title) like :pattern escape '!' or lower(p.description) like :pattern escape '!')
            """)
    Page<Post> search(@Param("categoryId") Long categoryId, @Param("type") PostType type,
                      @Param("pattern") String pattern, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Post p where p.id = :id")
    Optional<Post> lockById(@Param("id") Long id);
}
