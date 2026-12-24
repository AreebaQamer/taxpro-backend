package com.taxpro.service;

import com.taxpro.entity.Post;
import com.taxpro.repository.PostRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PostService {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private PostMetaService postMetaService;

    @Transactional
    public Page<Post> getAllPosts(String status, Pageable pageable) {
        Page<Post> posts;
        if (status != null && !status.isEmpty()) {
            posts = postRepository.findByPostStatus(status, pageable);
        } else {
            posts = postRepository.findAll(pageable);
        }
        addThumbnails(posts);
        return posts;
    }

    @Transactional
    public Post createPost(Post post) {
        LocalDateTime now = LocalDateTime.now();

        if (post.getPostDate() == null) post.setPostDate(now);
        if (post.getPostModified() == null) post.setPostModified(now);
        if (post.getPostStatus() == null) post.setPostStatus("draft");
        if (post.getPostType() == null) post.setPostType("blog");

        if (post.getPostName() == null || post.getPostName().isEmpty()) {
            post.setPostName(generateSlug(post.getPostTitle()));
        }

        if (post.getPostAuthor() == null) post.setPostAuthor(1L);
        if (post.getPostExcerpt() == null) post.setPostExcerpt("");
        if (post.getPostContent() == null) post.setPostContent("");
        if (post.getPostTitle() == null) post.setPostTitle("");
        if (post.getToPing() == null) post.setToPing("");
        if (post.getPinged() == null) post.setPinged("");
        if (post.getPostContentFiltered() == null) post.setPostContentFiltered("");
        if (post.getCommentStatus() == null) post.setCommentStatus("open");
        if (post.getPingStatus() == null) post.setPingStatus("open");
        if (post.getCommentCount() == null) post.setCommentCount(0L);
        if (post.getMenuOrder() == null) post.setMenuOrder(0);
        if (post.getPostMimeType() == null) post.setPostMimeType("");
        if (post.getPostPassword() == null) post.setPostPassword("");
        if (post.getPostParent() == null) post.setPostParent(0L);

        String imageData = post.getPostImage();
        post.setPostImage(null);

        Post saved = postRepository.save(post);

        if (imageData != null && !imageData.isEmpty()) {
            postMetaService.saveThumbnail(saved.getId(), imageData);
            saved.setPostImage(imageData);
        }
        return saved;
    }

    private String generateSlug(String title) {
        if (title == null) return "untitled";
        return title.toLowerCase()
                .replaceAll("[^a-z0-9\\s-]", "")
                .trim()
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-");
    }

    @Transactional
    public Post updatePost(Long id, Post updatedPost) {
        Post existing = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post not found with id: " + id));

        boolean titleChanged = updatedPost.getPostTitle() != null
                && !updatedPost.getPostTitle().equals(existing.getPostTitle());

        if (updatedPost.getPostTitle() != null) existing.setPostTitle(updatedPost.getPostTitle());
        if (updatedPost.getPostContent() != null) existing.setPostContent(updatedPost.getPostContent());
        if (updatedPost.getPostExcerpt() != null) existing.setPostExcerpt(updatedPost.getPostExcerpt());
        if (updatedPost.getPostStatus() != null) existing.setPostStatus(updatedPost.getPostStatus());
        if (titleChanged) existing.setPostName(generateSlug(updatedPost.getPostTitle()));

        existing.setPostModified(LocalDateTime.now());
        Post saved = postRepository.save(existing);

        if (updatedPost.getPostImage() != null && !updatedPost.getPostImage().isEmpty()) {
            postMetaService.saveThumbnail(saved.getId(), updatedPost.getPostImage());
            saved.setPostImage(updatedPost.getPostImage());
        } else {
            saved.setPostImage(postMetaService.getThumbnail(saved.getId()));
        }
        return saved;
    }

    public Optional<Post> getPostById(Long id) {
        Optional<Post> post = postRepository.findById(id);
        post.ifPresent(p -> p.setPostImage(postMetaService.getThumbnail(p.getId())));
        return post;
    }

    @Transactional
    public void deletePost(Long id) {
        if (!postRepository.existsById(id)) {
            throw new RuntimeException("Post not found with id: " + id);
        }
        postMetaService.deleteThumbnail(id);
        postRepository.deleteById(id);
    }

    @Transactional
    public Post publishPost(Long id) {
        return changeStatus(id, "publish");
    }

    @Transactional
    public Post moveToDraft(Long id) {
        return changeStatus(id, "draft");
    }

    private Post changeStatus(Long id, String status) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Post not found with id: " + id));
        post.setPostStatus(status);
        post.setPostModified(LocalDateTime.now());
        Post saved = postRepository.save(post);
        saved.setPostImage(postMetaService.getThumbnail(saved.getId()));
        return saved;
    }

    public Page<Post> getPublishedPosts(Pageable pageable) {
        Page<Post> posts = postRepository.findByPostStatus("publish", pageable);
        addThumbnails(posts);
        return posts;
    }

    public Page<Post> getPublishedPostsByType(Pageable pageable, String postType) {
        Page<Post> posts = postRepository.findByPostStatusAndPostType("publish", postType, pageable);
        addThumbnails(posts);
        return posts;
    }

    public long getTotalCount() {
        return postRepository.count();
    }

    public long getPublishedCount() {
        return postRepository.countByPostStatus("publish");
    }

    public long getDraftCount() {
        return postRepository.countByPostStatus("draft");
    }

    public Page<Post> searchPosts(String keyword, String status, Pageable pageable) {
        Page<Post> posts;
        if (status != null && !status.isEmpty()) {
            posts = postRepository.searchByKeywordAndStatus(keyword, status, pageable);
        } else {
            posts = postRepository.searchByKeyword(keyword, pageable);
        }
        addThumbnails(posts);
        return posts;
    }

    // Saari images ek hi query mein
    private void addThumbnails(Page<Post> posts) {
        if (posts.isEmpty()) return;
        List<Long> ids = posts.map(Post::getId).getContent();
        Map<Long, String> images = new HashMap<>();
        for (Object[] row : postRepository.findThumbnails(ids)) {
            if (row[1] != null) {
                images.put(((Number) row[0]).longValue(), row[1].toString());
            }
        }
        posts.forEach(p -> p.setPostImage(images.get(p.getId())));
    }
}