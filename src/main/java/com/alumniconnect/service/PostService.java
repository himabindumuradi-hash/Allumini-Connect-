package com.alumniconnect.service;

import com.alumniconnect.entity.Comment;
import com.alumniconnect.entity.Post;
import com.alumniconnect.entity.PostLike;
import com.alumniconnect.entity.Report;
import com.alumniconnect.entity.User;
import com.alumniconnect.entity.enums.NotificationType;
import com.alumniconnect.entity.enums.ReportStatus;
import com.alumniconnect.entity.enums.Role;
import com.alumniconnect.exception.BusinessException;
import com.alumniconnect.exception.ResourceNotFoundException;
import com.alumniconnect.repository.CommentRepository;
import com.alumniconnect.repository.PostLikeRepository;
import com.alumniconnect.repository.PostRepository;
import com.alumniconnect.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final ReportRepository reportRepository;
    private final NotificationService notificationService;
    private final EngagementService engagementService;

    @Transactional(readOnly = true)
    public List<Post> feed(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return postRepository.findAllByOrderByCreatedAtDesc();
        }
        return postRepository.search(keyword.trim());
    }

    @Transactional(readOnly = true)
    public Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found."));
    }

    @Transactional
    public Post createPost(User user, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("Write something before posting.");
        }
        Post post = Post.builder()
                .user(user)
                .content(content.trim())
                .build();
        postRepository.save(post);
        engagementService.log(user, "POST", user.getFullName() + " shared a new discussion post");
        return post;
    }

    @Transactional
    public Comment addComment(User user, Long postId, String content) {
        Post post = getPost(postId);
        if (content == null || content.isBlank()) {
            throw new BusinessException("Comment cannot be empty.");
        }
        Comment comment = Comment.builder()
                .post(post)
                .user(user)
                .commentContent(content.trim())
                .build();
        commentRepository.save(comment);
        if (!post.getUser().getId().equals(user.getId())) {
            notificationService.notify(post.getUser(),
                    user.getFullName() + " commented on your post.",
                    NotificationType.SYSTEM, "/forum#post-" + post.getId());
        }
        engagementService.log(user, "COMMENT", user.getFullName() + " commented on a discussion");
        return comment;
    }

    @Transactional
    public LikeResult toggleLike(User user, Long postId) {
        Post post = getPost(postId);
        PostLike existing = postLikeRepository.findByPostIdAndUserId(postId, user.getId()).orElse(null);
        boolean liked;
        if (existing != null) {
            postLikeRepository.delete(existing);
            liked = false;
        } else {
            postLikeRepository.save(PostLike.builder().post(post).user(user).build());
            liked = true;
            if (!post.getUser().getId().equals(user.getId())) {
                notificationService.notify(post.getUser(),
                        user.getFullName() + " liked your post.",
                        NotificationType.SYSTEM, "/forum#post-" + post.getId());
            }
        }
        long count = postLikeRepository.countByPostId(postId);
        return new LikeResult(liked, count);
    }

    @Transactional
    public void deletePost(Long postId, User actor) {
        Post post = getPost(postId);
        boolean owner = post.getUser().getId().equals(actor.getId());
        boolean admin = actor.getRole() == Role.ADMIN;
        if (!owner && !admin) {
            throw new BusinessException("You can only delete your own posts.");
        }
        reportRepository.deleteByPostId(postId);
        postRepository.delete(post);
        engagementService.log(actor, admin && !owner ? "MODERATION" : "POST",
                actor.getFullName() + " deleted a discussion post");
    }

    @Transactional
    public void deleteComment(Long commentId, User actor) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found."));
        boolean owner = comment.getUser().getId().equals(actor.getId());
        boolean admin = actor.getRole() == Role.ADMIN;
        if (!owner && !admin) {
            throw new BusinessException("You can only delete your own comments.");
        }
        commentRepository.delete(comment);
    }

    @Transactional
    public void reportPost(User reporter, Long postId, String reason, String details) {
        Post post = getPost(postId);
        if (post.getUser().getId().equals(reporter.getId())) {
            throw new BusinessException("You cannot report your own post.");
        }
        Report report = Report.builder()
                .reporter(reporter)
                .post(post)
                .reportedUser(post.getUser())
                .reason(reason == null || reason.isBlank() ? "Inappropriate content" : reason)
                .details(details)
                .status(ReportStatus.OPEN)
                .build();
        reportRepository.save(report);
        engagementService.log(reporter, "REPORT", reporter.getFullName() + " reported a discussion post");
    }

    @Transactional(readOnly = true)
    public long postCount() {
        return postRepository.count();
    }

    @Transactional(readOnly = true)
    public long commentCount() {
        return commentRepository.count();
    }

    @Transactional(readOnly = true)
    public List<Post> postsByUser(Long userId) {
        return postRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public record LikeResult(boolean liked, long count) {
    }
}
