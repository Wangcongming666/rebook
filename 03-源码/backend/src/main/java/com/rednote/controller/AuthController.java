package com.rednote.controller;

import com.rednote.application.user.AuthAppService;
import com.rednote.application.user.AuthAppService.AuthResponse;
import com.rednote.application.user.AuthAppService.LoginCmd;
import com.rednote.application.user.AuthAppService.RefreshCmd;
import com.rednote.application.user.AuthAppService.RegisterCmd;
import com.rednote.common.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthAppService authAppService;

    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterCmd cmd) {
        return Result.ok(authAppService.register(cmd));
    }

    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginCmd cmd) {
        return Result.ok(authAppService.login(cmd));
    }

    @PostMapping("/refresh")
    public Result<AuthResponse> refresh(@Valid @RequestBody RefreshCmd cmd) {
        return Result.ok(authAppService.refresh(cmd));
    }
}
