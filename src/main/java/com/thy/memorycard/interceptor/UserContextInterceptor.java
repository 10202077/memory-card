package com.thy.memorycard.interceptor;

import com.thy.memorycard.common.BaseContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class UserContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String header = request.getHeader("X-User-Id");
        if (header == null || header.isEmpty()){
            response.setStatus(401);
            return false;
        }

        try {
            long id = Long.parseLong(header);
            BaseContext.setCurrentUserId(id);
        } catch (NumberFormatException e) {
            response.setStatus(400);
            return false;
        }


        return true;

    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        BaseContext.removeCurrentUserId();
    }
}
