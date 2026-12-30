package com.thy.memorycard.controller;

import com.thy.memorycard.common.JwtUtil;
import com.thy.memorycard.common.TokenBlacklist;
import com.thy.memorycard.dto.UserRequest;
import com.thy.memorycard.service.UserService;
import com.thy.memorycard.vo.AuthVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
public class UserController {
    private final UserService userService;
    private final TokenBlacklist tokenBlacklist;
    private final JwtUtil jwtUtil;

    public UserController(UserService userService,TokenBlacklist tokenBlacklist,final JwtUtil jwtUtil){
        this.userService = userService;
        this.tokenBlacklist = tokenBlacklist;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/register")
    public AuthVO register(@RequestBody UserRequest req){
        AuthVO register = userService.register(req);
        return register;

    }

    @PostMapping("/login")
    public AuthVO login(@RequestBody UserRequest req){
        AuthVO login = userService.login(req);
        return login;

    }

    @PostMapping("/user/logout")
    public Map<String,Object> logout(HttpServletRequest request){
        String header = request.getHeader("Authorization");

        String token = header.trim().substring(7);


        long ttlSeconds = (jwtUtil.getExpireAtMillis(token) - System.currentTimeMillis()) / 1000;
        tokenBlacklist.add(token, ttlSeconds);


        return Map.of();
    }
}
