package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.common.Result;
import org.example.common.UserContext;
import org.example.dto.UserLoginReqDTO;
import org.example.dto.UserRegisterReqDTO;
import org.example.service.UserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public Result<Void> register(@RequestBody @Valid UserRegisterReqDTO req) {
        userService.register(req);
        return Result.success(null);
    }

    @PostMapping("/login")
    public Result<String> login(@RequestBody @Valid UserLoginReqDTO req) {
        String token = userService.login(req);
        return Result.success(token);
    }

    @GetMapping("/me")
    public Result<String> me() {
        return Result.success(UserContext.get());
    }

    @PostMapping("/logout")
    public Result<Void> logout(@RequestHeader("token") String token) {
        userService.logout(token);
        return Result.success(null);
    }
}
