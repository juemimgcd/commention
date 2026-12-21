package com.hmdp.controller;

import com.hmdp.dto.BlogCreateDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.ScrollResult;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.Blog;
import com.hmdp.service.BlogService;
import com.hmdp.utils.UserHolder;
import com.hmdp.vo.BlogVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/blog")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @PostMapping
    public Result<Long> saveBlog(@Valid @RequestBody BlogCreateDTO request) {
        return Result.ok(blogService.saveBlog(request));
    }

    @PutMapping("/like/{id}")
    public Result<Void> likeBlog(@PathVariable("id") Long id) {
        blogService.likeBlog(id);
        return Result.ok();
    }

    @GetMapping("/of/me")
    public Result<List<Blog>> queryMyBlog(@RequestParam(value = "current", defaultValue = "1") @Positive Integer current) {
        return Result.ok(blogService.queryByUser(UserHolder.getUser().getId(), current));
    }

    @GetMapping("/hot")
    public Result<List<BlogVO>> queryHotBlog(@RequestParam(value = "current", defaultValue = "1") @Positive Integer current) {
        return Result.ok(blogService.queryHotBlog(current));
    }

    @GetMapping("/{id}")
    public Result<BlogVO> queryBlogById(@PathVariable("id") Long id) {
        return Result.ok(blogService.queryBlogById(id));
    }

    @GetMapping("/likes/{id}")
    public Result<List<UserDTO>> queryBlogLikesById(@PathVariable("id") Long id) {
        return Result.ok(blogService.queryBlogLikesById(id));
    }

    @GetMapping("/of/user")
    public Result<List<Blog>> queryBlogByUserId(@RequestParam(value = "current", defaultValue = "1") @Positive Integer current,
                                                @RequestParam("id") Long id) {
        return Result.ok(blogService.queryByUser(id, current));
    }

    @GetMapping("/of/follow")
    public Result<ScrollResult<BlogVO>> queryBlogOfFollow(@RequestParam("lastId") @PositiveOrZero Long max,
                                                          @RequestParam(value = "offset", defaultValue = "0") @PositiveOrZero Integer offset) {
        return Result.ok(blogService.queryBlogOfFollow(max, offset));
    }
}