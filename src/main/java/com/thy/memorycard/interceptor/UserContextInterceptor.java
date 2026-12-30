package com.thy.memorycard.interceptor;

import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.common.JwtUtil;
import com.thy.memorycard.common.TokenBlacklist;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class UserContextInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final TokenBlacklist tokenBlacklist;

    public UserContextInterceptor(JwtUtil jwtUtil,TokenBlacklist tokenBlacklist) {
        this.jwtUtil = jwtUtil;
        this.tokenBlacklist = tokenBlacklist;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.trim().startsWith("Bearer ")) {
            response.setStatus(401);
            return false;
        }

        String token = header.trim().substring(7);
        if (token.isEmpty()) {
            response.setStatus(401);
            return false;
        }

        if(tokenBlacklist.contains(token)){
            response.setStatus(401);
            return false;
        }

        try {
            BaseContext.setCurrentUserId(jwtUtil.parseUserId(token));
        } catch (JwtException | IllegalArgumentException e) {
            response.setStatus(401);
            return false;
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        BaseContext.removeCurrentUserId();
    }
}
