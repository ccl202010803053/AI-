package com.novadesk.backend.controller;

import com.novadesk.backend.common.ApiResponse;
import com.novadesk.backend.dto.LoginRequest;
import com.novadesk.backend.dto.UpdateProfileRequest;
import com.novadesk.backend.security.SecurityUtils;
import com.novadesk.backend.service.AuthService;
import com.novadesk.backend.vo.LoginVo;
import com.novadesk.backend.vo.UserProfileVo;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginVo> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileVo> me() {
        return ApiResponse.success(authService.getProfile(SecurityUtils.getLoginUser().getUserId()));
    }

    @PutMapping("/profile")
    public ApiResponse<UserProfileVo> updateProfile(@RequestBody UpdateProfileRequest request) {
        return ApiResponse.success(authService.updateProfile(SecurityUtils.getLoginUser().getUserId(), request));
    }
}
