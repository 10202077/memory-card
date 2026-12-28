package com.thy.memorycard.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.thy.memorycard.common.JwtUtil;
import com.thy.memorycard.entity.Card;
import com.thy.memorycard.mapper.CardMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 接口层集成测试：真起 Tomcat，打真实 HTTP，能测到拦截器。
 *
 * <p>和 {@code ReviewServiceTest} 的分工：
 * <ul>
 *   <li>{@code ReviewServiceTest} —— 直接调 Service 方法，测【业务逻辑】，不启 Tomcat</li>
 *   <li>本类 —— 走 HTTP，测【接口契约】：状态码、拦截器、JSON 序列化</li>
 * </ul>
 *
 * <p><b>类上故意不加 {@code @Transactional}</b>：HTTP 请求跑在 Tomcat 的工作线程上，
 * 事务不跨线程，这个注解对请求没有任何作用，反而会让人误以为"有回滚保护"。
 *
 * <p><b>唯一会改数据的测试用 id=3</b>（它是 user 1 的卡，到期日 2026-12-21，今天起已到期，
 * 排在「今日待复习」列表末尾）—— 复习它会把到期日推到未来，{@code @AfterEach} 再还原回
 * 2026-12-21，所以测试之间无顺序依赖，可重复运行。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReviewControllerTest {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CardMapper cardMapper;

    /** id=3 是一张 user 1 的卡，到期日 2026-12-21（今天到期，排在今日列表末尾） */
    private static final Long 复习测试用卡ID = 3L;

    /**
     * 把 id=3 还原成测试前的状态。
     *
     * <p>为什么用写死值而不是"先查出来再还原"：如果上一次跑测试中途失败、
     * 没跑到 {@code @AfterEach}，库里就留着脏状态；下次跑会把脏状态当成"原状态"记下来，
     * 越还原越错。写死值以库里已经核对过的真实数据为准。
     */
    @AfterEach
    void 还原复习测试用卡() {
        Card current = cardMapper.selectById(复习测试用卡ID, 1L);
        Card restore = new Card();
        restore.setId(复习测试用卡ID);
        restore.setUserId(1L);
        restore.setVersion(current.getVersion());
        restore.setRepetition(3);
        restore.setReviewInterval(15);
        restore.setEaseFactor(2.60);
        restore.setNextReviewDate(LocalDate.of(2026, 12, 21));
        cardMapper.updateReviewState(restore);
    }

    // ---------- 一、正常路径 ----------

    /**
     * 正常复习一张自己的卡 → 200。
     *
     * <p>用 id=3：它是 user 1 的卡，到期日 2026-12-21（今天到期，在今日列表末尾）；
     * 复习后到期日被推到未来，{@code @AfterEach} 再还原回 2026-12-21，不影响别的测试。
     */
    @Test
    void 正常复习返回200() {
        Integer version = cardMapper.selectById(复习测试用卡ID, 1L).getVersion();
        ResponseEntity<String> resp = post("/user/card/review/3", "{\"q\":4,\"version\":" + version + "}", 1L);

        assertEquals(HttpStatus.OK, resp.getStatusCode());
        // 乐观锁：复习成功后 version +1
        assertEquals(version + 1, cardMapper.selectById(复习测试用卡ID, 1L).getVersion());

        // 返回体是 SM-2 的新状态：q=4 → repetition 3→4、EF 不变、间隔 15→39 天
        JsonNode body = readTree(resp.getBody());
        assertEquals(4, body.get("repetition").asInt());
        assertEquals(39, body.get("interval").asInt());
        assertEquals(2.60, body.get("easeFactor").asDouble(), 1e-6);
    }

    /**
     * 今日待复习列表 → 200，返回裸数组，且按 next_review_date ASC, id ASC 排序。
     *
     * <p>库里 user 1 到期的四张卡（按到期日升序，同日按 id 升序）：
     * <pre>
     *   id=2  next_review_date=2026-12-05
     *   id=4  next_review_date=2026-12-07
     *   id=1  next_review_date=2026-12-10
     *   id=3  next_review_date=2026-12-21（今天到期：<= 含当天）
     * </pre>
     * id=5 属于 user 2，不该出现。
     *
     * <p>所以返回顺序必须是 [2, 4, 1, 3]。SQL 里少写一个排序键，这个断言就挂。
     */
    @Test
    void 今日待复习列表返回200且按到期日升序() throws Exception {
        ResponseEntity<String> resp = get("/user/card/due", 1L);

        assertEquals(HttpStatus.OK, resp.getStatusCode());

        JsonNode arr = readTree(resp.getBody());
        assertEquals(4, arr.size());
        assertEquals(2L, arr.get(0).get("id").asLong());
        assertEquals(4L, arr.get(1).get("id").asLong());
        assertEquals(1L, arr.get(2).get("id").asLong());
        assertEquals(3L, arr.get(3).get("id").asLong());

        // 契约：返回裸数组，不包 data；且不含内部字段
        assertEquals("2026-12-05", arr.get(0).get("nextReviewDate").asText());
        assertFalse(arr.get(0).has("userId"));
        assertFalse(arr.get(0).has("easeFactor"));
        // 乐观锁：due 列表带 version，复习时原样带回
        assertTrue(arr.get(0).get("version").isInt());
    }

    // ---------- 二、拦截器分支 ----------

    /** 没带 Authorization 头 → 401 */
    @Test
    void 不带头返回401() {
        ResponseEntity<String> resp = restTemplate.getForEntity("/user/card/due", String.class);

        assertEquals(HttpStatus.UNAUTHORIZED, resp.getStatusCode());
    }

    /** Authorization 头里的 token 非法（验签失败）→ 401 */
    @Test
    void 头格式错返回401() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer abc");

        ResponseEntity<String> exchange = restTemplate.exchange("/user/card/due", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getStatusCode());
    }

    // ---------- 三、参数与越权分支 ----------

    /** q=9 超出 0~5 → 400 */
    @Test
    void 评分越界返回400() {
        ResponseEntity<String> resp = post("/user/card/review/1", "{\"q\":9,\"version\":0}", 1L);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    /** 请求体里没有 q → 400（前端漏传字段） */
    @Test
    void 缺q返回400() {
        ResponseEntity<String> resp = post("/user/card/review/1", "{\"version\":0}", 1L);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    /** 请求体里没有 version → 400（乐观锁版本号必传） */
    @Test
    void 缺version返回400() {
        ResponseEntity<String> resp = post("/user/card/review/1", "{\"q\":4}", 1L);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    /** 复习别人的卡（id=5 属于 user 2）→ 404 */
    @Test
    void 别人的卡返回404() {
        ResponseEntity<String> resp = post("/user/card/review/5", "{\"q\":4,\"version\":0}", 1L);

        assertEquals(HttpStatus.NOT_FOUND, resp.getStatusCode());
    }

    /** 版本号对不上（旧页面 / 被别的请求改过）→ 409，且不改卡 */
    @Test
    void 版本不一致返回409() {
        Card before = cardMapper.selectById(复习测试用卡ID, 1L);
        ResponseEntity<String> resp = post("/user/card/review/3",
                "{\"q\":4,\"version\":" + (before.getVersion() + 1) + "}", 1L);

        assertEquals(HttpStatus.CONFLICT, resp.getStatusCode());

        Card after = cardMapper.selectById(复习测试用卡ID, 1L);
        assertEquals(before.getVersion(), after.getVersion());
        assertEquals(before.getRepetition(), after.getRepetition());
    }

    // ---------- 四、新增卡片 ----------

    /**
     * 新增一张卡 → 200，返回新建的卡（8 个字段）。
     *
     * <p>断言要点：
     * <ul>
     *   <li>id 有值（不是 null）——靠 Mapper 的 @Options(useGeneratedKeys) 回填</li>
     *   <li>repetition = 0 ——走数据库列默认值，不是 null</li>
     *   <li>firstDate = nextReviewDate = 今天 —— 新卡当天就要能复习</li>
     *   <li>subjectId / tags 为 null —— 一期不收这两个字段</li>
     * </ul>
     */
    @Test
    void 新增卡片返回200() {
        ResponseEntity<String> resp = post("/user/card", "{\"question\":\"集成测试新建的卡\",\"answer\":\"这是答案\"}", 1L);

        assertEquals(HttpStatus.OK, resp.getStatusCode());

        JsonNode body = readTree(resp.getBody());
        assertTrue(body.get("id").asLong() > 0);
        assertEquals("集成测试新建的卡", body.get("question").asText());
        assertEquals("这是答案", body.get("answer").asText());
        assertEquals(0, body.get("repetition").asInt());
        assertEquals(today(), body.get("firstDate").asText());
        assertEquals(today(), body.get("nextReviewDate").asText());
        assertTrue(body.get("subjectId").isNull());
        assertTrue(body.get("tags").isNull());

        // 清理：这张卡会进「今日待复习」列表，不删会污染别的断言
        cardMapper.deleteById(body.get("id").asLong());
    }

    /**
     * 新增时 question 为空（去掉首尾空格后）→ 400
     */
    @Test
    void 新增卡片问题为空返回400() {
        ResponseEntity<String> resp = post("/user/card", "{\"question\":\"   \",\"answer\":\"x\"}", 1L);

        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    /**
     * 新增时不带登录态 → 401
     */
    @Test
    void 新增卡片不带登录态返回401() {
        ResponseEntity<String> resp = post("/user/card", "{\"question\":\"x\"}", null);

        assertEquals(HttpStatus.UNAUTHORIZED, resp.getStatusCode());
    }

    /**
     * 新增的卡立刻出现在「今日待复习」列表里（next_review_date = 建卡当天）。
     *
     * <p>这是「新卡当天就要能复习」这条业务规则的端到端证据。
     */
    @Test
    void 新增的卡立刻出现在今日待复习列表() {
        ResponseEntity<String> addResp = post("/user/card", "{\"question\":\"建完就要能练\"}", 1L);
        assertEquals(HttpStatus.OK, addResp.getStatusCode());
        long newId = readTree(addResp.getBody()).get("id").asLong();

        ResponseEntity<String> listResp = get("/user/card/due", 1L);
        JsonNode arr = readTree(listResp.getBody());

        boolean found = false;
        for (JsonNode node : arr) {
            if (node.get("id").asLong() == newId) {
                found = true;
                break;
            }
        }
        assertTrue(found, "新建的卡没有出现在今日待复习列表里");

        cardMapper.deleteById(newId);
    }

    // ---------- 工具方法 ----------

    private ResponseEntity<String> get(String path, Long userId) {
        HttpHeaders headers = new HttpHeaders();
        if (userId != null) {
            headers.set("Authorization", "Bearer " + jwtUtil.generate(userId));
        }
        return restTemplate.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    private ResponseEntity<String> post(String path, String body, Long userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (userId != null) {
            headers.set("Authorization", "Bearer " + jwtUtil.generate(userId));
        }


        return restTemplate.exchange(path, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
    }

    /** 服务端的「今天」，与业务代码里的 LocalDate.now() 同源 */
    private String today() {
        return LocalDate.now().toString();
    }

    private JsonNode readTree(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (Exception e) {
            throw new AssertionError("响应体不是合法 JSON: " + body, e);
        }
    }
}
