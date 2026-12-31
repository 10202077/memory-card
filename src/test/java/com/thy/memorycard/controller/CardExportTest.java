package com.thy.memorycard.controller;

import com.thy.memorycard.common.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 导出 Markdown 接口测试：走 HTTP，验状态码、响应头、正文。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CardExportTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void 导出返回markdown附件() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + jwtUtil.generate(1L));
        ResponseEntity<byte[]> resp = restTemplate.exchange("/user/card/export", HttpMethod.GET, new HttpEntity<>(headers), byte[].class);

        assertEquals(200, resp.getStatusCodeValue());
        assertNotNull(resp.getHeaders().getContentType());
        assertTrue(resp.getHeaders().getContentType().toString().startsWith("text/markdown"), "Content-Type 应为 text/markdown");
        String cd = resp.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        assertNotNull(cd);
        assertTrue(cd.contains("attachment") && cd.contains("memory-card-export.md"), "应带 attachment 下载头");

        String body = new String(resp.getBody(), StandardCharsets.UTF_8);
        assertTrue(body.startsWith("# memory-card 导出"), "应以标题开头");
        assertTrue(body.contains("## "), "应有科目分组标题");
        assertTrue(body.contains("- 下次复习："), "每条卡片应带下次复习日期");
    }

    @Test
    void 无头导出401() {
        ResponseEntity<String> resp = restTemplate.exchange("/user/card/export", HttpMethod.GET, new HttpEntity<>(new HttpHeaders()), String.class);
        assertEquals(401, resp.getStatusCodeValue());
    }
}
