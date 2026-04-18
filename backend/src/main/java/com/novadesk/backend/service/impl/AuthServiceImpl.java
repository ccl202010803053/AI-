package com.novadesk.backend.service.impl;

import com.novadesk.backend.dto.LoginRequest;
import com.novadesk.backend.dto.UpdateProfileRequest;
import com.novadesk.backend.entity.User;
import com.novadesk.backend.exception.BizException;
import com.novadesk.backend.repository.UserRepository;
import com.novadesk.backend.security.JwtTokenProvider;
import com.novadesk.backend.service.AuthService;
import com.novadesk.backend.vo.LoginVo;
import com.novadesk.backend.vo.UserProfileVo;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl extends ServiceSupport implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public LoginVo login(LoginRequest request) {
        User user = userRepository.findByAccount(request.getAccount())
            .orElseThrow(() -> new BizException(4004, "账号或密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BizException(4004, "账号或密码错误");
        }
        return LoginVo.builder()
            .token(jwtTokenProvider.generateToken(user.getId(), user.getAccount()))
            .user(toUserProfile(user))
            .build();
    }

    @Override
    public UserProfileVo getProfile(Long userId) {
        return toUserProfile(getUser(userId));
    }

    @Override
    @Transactional
    public UserProfileVo updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getUser(userId);
        if (request.getName() != null) user.setName(request.getName());
        if (request.getRole() != null) user.setRole(request.getRole());
        if (request.getAvatar() != null) user.setAvatar(request.getAvatar());
        if (request.getTeam() != null) user.setTeam(request.getTeam());
        if (request.getBio() != null) user.setBio(request.getBio());
        if (request.getDefaultModel() != null) user.setDefaultModel(request.getDefaultModel());
        if (request.getTheme() != null) user.setTheme(request.getTheme());
        return toUserProfile(userRepository.save(user));
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new BizException(4040, "用户不存在"));
    }
}
