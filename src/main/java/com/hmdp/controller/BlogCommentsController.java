package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.entity.BlogComments;
import com.hmdp.service.BlogCommentsService;
import com.hmdp.utils.UserHolder;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/blog-comments")
public class BlogCommentsController {
    private final BlogCommentsService commentsService;

    public record CreateComment(@NotNull @Positive Long blogId, @NotBlank String content) {}

    @PostMapping
    public Result<Long> create(@Valid @RequestBody CreateComment request) {
        String content = request.content().strip();
        if (content.codePointCount(0, content.length()) > 255) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "评论最多 255 个码点");
        }
        return Result.ok(commentsService.addComment(request.blogId(), UserHolder.getUser().getId(), content));
    }

    @GetMapping("/of/blog/{blogId}")
    public Result<List<BlogComments>> list(@PathVariable Long blogId, @RequestParam(defaultValue = "1") @Positive int current) {
        return Result.ok(commentsService.listComments(blogId, current));
    }
}