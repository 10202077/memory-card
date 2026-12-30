package com.thy.memorycard.controller;

import com.thy.memorycard.common.JwtUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 登出（JWT 黑名单）接口层集成测试：真起 Tomcat + 真连 Redis。
 *
 * <p>类上故意不加 {@code @Transactional}（HTTP 跑在 Tomcat 线程上，事务不跨线程）。
 * 每个用例结束后清掉自己产生的 Redis 黑名单 key，不污染后续用例。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserLogoutTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private StringRedisTemplate redisTemplate;

    /** 本用例里生成过的 token，@AfterEach 统一删黑名单 key。 */
    private final List<String> tokens = new ArrayList<>();

    private String newToken(Long userId) {
        String token = jwtUtil.generate(userId);
        tokens.add(token);
        return token;
    }

    @AfterEach
    void 清理黑名单key() {
        for (String token : tokens) {
            redisTemplate.delete("jwt:blacklist:" + token);
        }
        tokens.clear();
    }

    private ResponseEntity<String> 请求(HttpMethod method, String path, String token) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.set("Authorization", "Bearer " + token);
        }
        return restTemplate.exchange(path, method, new HttpEntity<>(headers), String.class);
    }

    @Test
    void 登出返回200且同token再访问401() {
        String token = newToken(1L);
        assertEquals(200, 请求(HttpMethod.GET, "/user/card/due", token).getStatusCodeValue());

        ResponseEntity<String> logout = 请求(HttpMethod.POST, "/user/logout", token);
        assertEquals(200, logout.getStatusCodeValue());
        assertEquals("{}", logout.getBody());

        // 黑名单 key 在 Redis 里，TTL 在 (0, 7 天] 之间（= token 剩余有效期）
        Long ttl = redisTemplate.getExpire("jwt:blacklist:" + token, TimeUnit.SECONDS);
        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= 7 * 24 * 3600L, "TTL 应为 token 剩余秒数，实际=" + ttl);

        // 同一个 token 再访问 → 401；再登出 → 401（已被黑名单拦住）
        assertEquals(401, 请求(HttpMethod.GET, "/user/card/due", token).getStatusCodeValue());
        assertEquals(401, 请求(HttpMethod.POST, "/user/logout", token).getStatusCodeValue());
    }

    @Test
    void 重新登录新token不受影响() throws Exception {
        String oldToken = newToken(1L);
        assertEquals(200, 请求(HttpMethod.POST, "/user/logout", oldToken).getStatusCodeValue());
        assertEquals(401, 请求(HttpMethod.GET, "/user/card/due", oldToken).getStatusCodeValue());

        // JWT 的 iat/exp 精度到秒：同一秒内为同一用户再签一次会得到一模一样的 token，
        // 等 1.1 秒保证新 token 与旧 token 不同
        Thread.sleep(1100);
        String newToken = newToken(1L);
        assertEquals(200, 请求(HttpMethod.GET, "/user/card/due", newToken).getStatusCodeValue());
    }

    @Test
    void 无头或坏token登出401() {
        assertEquals(401, 请求(HttpMethod.POST, "/user/logout", null).getStatusCodeValue());

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer abc");
        ResponseEntity<String> resp = restTemplate.exchange("/user/logout", HttpMethod.POST, new HttpEntity<>(headers), String.class);
        assertEquals(401, resp.getStatusCodeValue());
    }
}
