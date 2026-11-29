package com.example.board.controller;

import com.example.board.dto.PostRequest;
import com.example.board.entity.Member;
import com.example.board.enums.PostType;
import com.example.board.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/posts")
public class PostController {
    private final PostService posts;

    @GetMapping
    public String list(@RequestParam(required = false) Long categoryId,
                       @RequestParam(required = false) PostType type,
                       @RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("postPage", posts.list(categoryId, type, q,
                PageRequest.of(Math.max(0, page), 15, Sort.by(Sort.Direction.DESC, "id"))));
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("type", type);
        model.addAttribute("q", q);
        addChoices(model);
        return "posts/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, @AuthenticationPrincipal Member member, Model model) {
        var post = posts.read(id);
        model.addAttribute("post", post);
        model.addAttribute("owner", member != null && post.ownedBy(member.getUserId()));
        return "posts/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("postRequest", new PostRequest());
        return form(model, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute PostRequest postRequest, BindingResult binding,
                         @AuthenticationPrincipal Member member, Model model) {
        if (!binding.hasErrors()) {
            try {
                return "redirect:/posts/" + posts.create(postRequest, member.getUserId());
            } catch (IllegalArgumentException ex) {
                binding.rejectValue("categoryId", "unknownCategory", ex.getMessage());
            }
        }
        return form(model, null);
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, @AuthenticationPrincipal Member member, Model model) {
        var post = posts.ownedPost(id, member.getUserId());
        PostRequest request = new PostRequest();
        request.setTitle(post.title());
        request.setDescription(post.description());
        request.setCategoryId(post.categoryId());
        request.setPostType(post.postType());
        model.addAttribute("postRequest", request);
        return form(model, id);
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute PostRequest postRequest,
                         BindingResult binding, @AuthenticationPrincipal Member member, Model model) {
        if (binding.hasErrors()) {
            posts.ownedPost(id, member.getUserId());
        } else {
            try {
                posts.update(id, postRequest, member.getUserId());
                return "redirect:/posts/" + id;
            } catch (IllegalArgumentException ex) {
                binding.rejectValue("categoryId", "unknownCategory", ex.getMessage());
            }
        }
        return form(model, id);
    }

    @GetMapping("/{id}/delete")
    public String deleteForm(@PathVariable Long id, @AuthenticationPrincipal Member member, Model model) {
        model.addAttribute("post", posts.ownedPost(id, member.getUserId()));
        return "posts/delete";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @AuthenticationPrincipal Member member) {
        posts.delete(id, member.getUserId());
        return "redirect:/posts";
    }

    private String form(Model model, Long id) {
        addChoices(model);
        model.addAttribute("postId", id);
        return "posts/form";
    }

    private void addChoices(Model model) {
        model.addAttribute("categories", posts.categories());
        model.addAttribute("types", PostType.values());
    }
}
