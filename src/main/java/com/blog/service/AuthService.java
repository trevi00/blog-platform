package com.blog.service;

import com.blog.dto.LoginRequest;
import com.blog.dto.LoginResponse;
import com.blog.dto.UserResponse;
import com.blog.entity.User;
import com.blog.repository.UserRepository;
import com.blog.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final UserRepository userRepository;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        log.info("로그인 시도: username={}", request.getUsername());
        
        // 인증 수행
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        // JWT 토큰 생성
        String jwt = jwtUtils.generateJwtToken(authentication);
        Long expiresIn = jwtUtils.getExpirationFromJwtToken(jwt) - System.currentTimeMillis();

        // 사용자 정보 조회
        User user = userRepository.findByUsernameAndActive(request.getUsername(), true)
                .orElseThrow(() -> new IllegalStateException("인증된 사용자를 찾을 수 없습니다"));

        UserResponse userResponse = UserResponse.from(user);
        
        log.info("로그인 성공: userId={}, username={}", user.getId(), user.getUsername());
        
        return LoginResponse.of(jwt, expiresIn, userResponse);
    }

    public UserResponse getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("인증되지 않은 사용자입니다");
        }

        String username = authentication.getName();
        User user = userRepository.findByUsernameAndActive(username, true)
                .orElseThrow(() -> new IllegalStateException("현재 사용자를 찾을 수 없습니다"));

        return UserResponse.from(user);
    }

    public void logout() {
        SecurityContextHolder.clearContext();
        log.info("로그아웃 완료");
    }
}