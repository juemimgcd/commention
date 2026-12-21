package com.hmdp.controller;

import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.service.UserInfoService;
import com.hmdp.service.UserService;
import com.hmdp.utils.UserHolder;
import com.hmdp.vo.UserInfoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final UserInfoService userInfoService;

    @PostMapping("code")
    public Result<Void> sendCode(@RequestParam("phone") String phone) {
        userService.sendCode(phone);
        return Result.ok();
    }

    @PostMapping("/login")
    public Result<String> login(@RequestBody LoginFormDTO loginForm) {
        return Result.ok(userService.login(loginForm));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String token) {
        userService.logout(token);
        return Result.ok();
    }

    @GetMapping("/me")
    public Result<UserDTO> me() {
        return Result.ok(UserHolder.getUser());
    }

    @GetMapping("/info/{id}")
    public Result<UserInfoVO> info(@PathVariable("id") Long userId) {
        return Result.ok(userInfoService.getProfile(userId));
    }

    @GetMapping("/{id}")
    public Result<UserDTO> queryUserById(@PathVariable("id") Long userId) {
        return Result.ok(userService.findById(userId));
    }

    @PostMapping("/sign")
    public Result<Void> sign() {
        userService.sign();
        return Result.ok();
    }

    @GetMapping("/sign/count")
    public Result<Integer> signCount() {
        return Result.ok(userService.signCount());
    }
}