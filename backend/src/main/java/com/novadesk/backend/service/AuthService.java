package com.novadesk.backend.service;

import com.novadesk.backend.dto.LoginRequest;
import com.novadesk.backend.dto.UpdateProfileRequest;
import com.novadesk.backend.vo.LoginVo;
import com.novadesk.backend.vo.UserProfileVo;

public interface AuthService {

    LoginVo login(LoginRequest request);

    UserProfileVo getProfile(Long userId);

    UserProfileVo updateProfile(Long userId, UpdateProfileRequest request);
}
