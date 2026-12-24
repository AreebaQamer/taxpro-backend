package com.taxpro.controller;

import com.taxpro.repository.PostRepository;
import com.taxpro.service.PostMetaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public-posts")
@CrossOrigin(origins = {"http://localhost:3000", "https://sqamer.com"})
public class PublicPostController {

    private final PostRepository repo;
    private final PostMetaService meta;

    public PublicPostController(PostRepository repo, PostMetaService meta) {
        this.repo = repo;
        this.meta = meta;
    }

    @GetMapping("/{slug}")
    public ResponseEntity<?> one(@PathVariable String slug) {
        return repo.findFirstByPostNameAndPostStatus(slug, "publish")
                .map(p -> {
                    p.setPostImage(meta.getThumbnail(p.getId()));
                    return ResponseEntity.ok(p);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}