package com.taxpro.repository;

import com.taxpro.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {

    Page<Post> findByPostStatus(String postStatus, Pageable pageable);

    long countByPostStatus(String postStatus);

    @Query("SELECT p FROM Post p WHERE p.postStatus = 'publish' AND p.postType = 'post'")
    Page<Post> findAllPublishedPosts(Pageable pageable);

    @Query("SELECT p FROM Post p WHERE p.postStatus = 'publish' AND p.postType = 'post' AND p.postDate < :cutoff")
    Page<Post> findPublishedPostsBefore2026(@Param("cutoff") LocalDateTime cutoff, Pageable pageable);

    @Query("SELECT p FROM Post p WHERE p.id = :id AND p.postStatus = 'publish'")
    Optional<Post> findPublishedPostById(@Param("id") Long id);

    @Query("SELECT pm.metaValue FROM PostMeta pm WHERE pm.postId = :postId AND pm.metaKey = '_thumbnail_url'")
    String findThumbnailByPostId(@Param("postId") Long postId);

    @Query("SELECT pm.postId, pm.metaValue FROM PostMeta pm " +
           "WHERE pm.metaKey = '_thumbnail_url' AND pm.postId IN :ids")
    List<Object[]> findThumbnails(@Param("ids") List<Long> ids);

    @Query("SELECT p FROM Post p WHERE " +
           "LOWER(p.postTitle) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.postContent) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.postExcerpt) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<Post> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    @Query("SELECT p FROM Post p WHERE p.postStatus = :status AND " +
           "(LOWER(p.postTitle) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.postContent) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.postExcerpt) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Post> searchByKeywordAndStatus(@Param("keyword") String keyword,
                                        @Param("status") String status,
                                        Pageable pageable);

    Page<Post> findByPostStatusAndPostType(String status, String postType, Pageable pageable);

    Page<Post> findByPostType(String postType, Pageable pageable);

    interface PostCard {
        Long getId();
        String getPostTitle();
        String getPostName();
        String getPostExcerpt();
        LocalDateTime getPostDate();
    }

    @Query("SELECT p.id AS id, p.postTitle AS postTitle, p.postName AS postName, " +
           "p.postExcerpt AS postExcerpt, p.postDate AS postDate " +
           "FROM Post p WHERE p.postStatus = 'publish'")
    Page<PostCard> findCards(Pageable pageable);

    Optional<Post> findFirstByPostNameAndPostStatus(String postName, String postStatus);
}