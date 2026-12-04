package com.alumniconnect.controller;

import com.alumniconnect.dto.CommentForm;
import com.alumniconnect.dto.PostForm;
import com.alumniconnect.entity.User;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.security.UserPrincipal;
import com.alumniconnect.service.PostService;
import com.alumniconnect.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final UserService userService;

    @GetMapping("/forum")
    public String forum(@RequestParam(required = false) String keyword,
                        @AuthenticationPrincipal UserPrincipal principal,
                        Model model) {
        User current = userService.getById(principal.getId());
        model.addAttribute("posts", postService.feed(keyword));
        model.addAttribute("keyword", keyword);
        model.addAttribute("postForm", new PostForm());
        model.addAttribute("commentForm", new CommentForm());
        model.addAttribute("currentUserId", current.getId());
        return "forum/index";
    }

    @PostMapping("/forum/posts")
    public String createPost(@Valid @ModelAttribute("postForm") PostForm postForm,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal UserPrincipal principal,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/forum";
        }
        try {
            postService.createPost(userService.getById(principal.getId()), postForm.getContent());
            redirectAttributes.addFlashAttribute("success", "Your post is live in the forum.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/forum";
    }

    @PostMapping("/forum/posts/{id}/comment")
    public String comment(@PathVariable Long id,
                          @Valid @ModelAttribute("commentForm") CommentForm commentForm,
                          BindingResult bindingResult,
                          @AuthenticationPrincipal UserPrincipal principal,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/forum#post-" + id;
        }
        try {
            postService.addComment(userService.getById(principal.getId()), id, commentForm.getContent());
            redirectAttributes.addFlashAttribute("success", "Comment added.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/forum#post-" + id;
    }

    @PostMapping("/forum/posts/{id}/like")
    public String like(@PathVariable Long id,
                       @AuthenticationPrincipal UserPrincipal principal,
                       RedirectAttributes redirectAttributes) {
        try {
            PostService.LikeResult result = postService.toggleLike(userService.getById(principal.getId()), id);
            redirectAttributes.addFlashAttribute("success", result.liked() ? "Post liked." : "Like removed.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/forum#post-" + id;
    }

    @PostMapping("/forum/posts/{id}/delete")
    public String deletePost(@PathVariable Long id,
                             @AuthenticationPrincipal UserPrincipal principal,
                             RedirectAttributes redirectAttributes) {
        try {
            postService.deletePost(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Post deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/forum";
    }

    @PostMapping("/forum/comments/{id}/delete")
    public String deleteComment(@PathVariable Long id,
                                @RequestParam(defaultValue = "0") Long postId,
                                @AuthenticationPrincipal UserPrincipal principal,
                                RedirectAttributes redirectAttributes) {
        try {
            postService.deleteComment(id, userService.getById(principal.getId()));
            redirectAttributes.addFlashAttribute("success", "Comment deleted.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/forum#post-" + postId;
    }

    @PostMapping("/forum/posts/{id}/report")
    public String report(@PathVariable Long id,
                         @RequestParam(required = false) String reason,
                         @RequestParam(required = false) String details,
                         @AuthenticationPrincipal UserPrincipal principal,
                         RedirectAttributes redirectAttributes) {
        try {
            postService.reportPost(userService.getById(principal.getId()), id, reason, details);
            redirectAttributes.addFlashAttribute("success", "Thank you. Your report has been sent to the moderators.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/forum#post-" + id;
    }
}
