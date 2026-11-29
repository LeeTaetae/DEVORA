package com.example.board.service;

import com.example.board.dto.PostRequest;
import com.example.board.dto.PostView;
import com.example.board.entity.Category;
import com.example.board.entity.Post;
import com.example.board.enums.PostType;
import com.example.board.repository.CategoryRepository;
import com.example.board.repository.MemberRepository;
import com.example.board.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {
    private final PostRepository posts;
    private final CategoryRepository categories;
    private final MemberRepository members;

    public List<Category> categories() {
        return categories.findAll(Sort.by("categoryName"));
    }

    public Page<PostView> list(Long categoryId, PostType type, String query, Pageable pageable) {
        String pattern = "%" + query.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return posts.search(categoryId, type, pattern, pageable).map(this::view);
    }

    @Transactional
    public PostView read(Long id) {
        Post post = posts.lockById(id).orElseThrow(this::missingPost);
        post.setViewCount(post.getViewCount() + 1);
        return view(post);
    }

    public PostView ownedPost(Long id, Long memberId) {
        return view(requireOwner(posts.findById(id).orElseThrow(this::missingPost), memberId));
    }

    @Transactional
    public Long create(PostRequest request, Long memberId) {
        Post post = new Post();
        post.setAuthor(members.findById(memberId).orElseThrow(() -> new AccessDeniedException("회원 정보가 없습니다.")));
        apply(post, request);
        return posts.save(post).getId();
    }

    @Transactional
    public void update(Long id, PostRequest request, Long memberId) {
        Post post = requireOwner(posts.lockById(id).orElseThrow(this::missingPost), memberId);
        apply(post, request);
        post.setUpdated_at(new Date());
    }

    @Transactional
    public void delete(Long id, Long memberId) {
        posts.delete(requireOwner(posts.lockById(id).orElseThrow(this::missingPost), memberId));
    }

    private void apply(Post post, PostRequest request) {
        post.setCategory(categories.findById(request.getCategoryId()).orElseThrow(
                () -> new IllegalArgumentException("등록된 카테고리를 선택해주세요.")));
        post.setTitle(request.getTitle().strip());
        post.setDescription(request.getDescription());
        post.setPostType(request.getPostType());
    }

    private Post requireOwner(Post post, Long memberId) {
        if (memberId == null || post.getAuthor() == null || !memberId.equals(post.getAuthor().getUserId())) {
            throw new AccessDeniedException("게시글 작성자만 수정하거나 삭제할 수 있습니다.");
        }
        return post;
    }

    private ResponseStatusException missingPost() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "게시글을 찾을 수 없습니다.");
    }

    private PostView view(Post post) {
        var author = post.getAuthor();
        var category = post.getCategory();
        return new PostView(post.getId(), post.getTitle(), post.getDescription(),
                author == null ? null : author.getUserId(), author == null ? "작성자 정보 없음" : author.getName(),
                category == null ? null : category.getId(), category == null ? "미분류" : category.getCategoryName(),
                post.getPostType(), post.getViewCount(), dateTime(post.getCreated_at()), dateTime(post.getUpdated_at()));
    }

    private LocalDateTime dateTime(Date value) {
        return value == null ? null : LocalDateTime.ofInstant(Instant.ofEpochMilli(value.getTime()), ZoneId.systemDefault());
    }
}
