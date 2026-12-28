package com.thy.memorycard.service;

import com.thy.memorycard.algorithm.Sm2Result;
import com.thy.memorycard.entity.Card;
import com.thy.memorycard.mapper.CardMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class ReviewServiceTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private CardMapper cardMapper;

    /** 把 id=1 的卡摆成一个确定的已知状态：复习过 1 次、间隔 1 天、EF 已触底在 1.3 */
    private Integer prepareCard() {
        Card current = cardMapper.selectById(1L, 1L);
        Card setup = new Card();
        setup.setId(1L);
        setup.setUserId(1L);
        setup.setVersion(current.getVersion());
        setup.setRepetition(1);
        setup.setReviewInterval(1);
        setup.setEaseFactor(1.3);
        setup.setNextReviewDate(LocalDate.now());
        cardMapper.updateReviewState(setup);
        // updateReviewState 会把 version +1，重新查一次：这是复习请求应带的版本号
        return cardMapper.selectById(1L, 1L).getVersion();
    }

    @Test
    void 正常复习() {
        Integer version = prepareCard();

        Sm2Result result = reviewService.review(1L, 1L, 4, version);

        // 返回值：q=4 → EF 不变（1.3 已触底）、repetition 1→2、间隔 6 天
        assertEquals(2, result.repetition());
        assertEquals(6, result.interval());
        assertEquals(1.3, result.easeFactor(), 1e-6);
        assertEquals(LocalDate.now().plusDays(6), result.nextReviewDate());

        // 落库检查：返回值对 ≠ 数据真写进去了，再查一次库确认
        Card after = cardMapper.selectById(1L, 1L);
        assertEquals(2, after.getRepetition());
        assertEquals(6, after.getReviewInterval());
        assertEquals(1.3, after.getEaseFactor(), 1e-6);
        assertEquals(LocalDate.now().plusDays(6), after.getNextReviewDate());
        // 乐观锁：复习成功后 version +1
        assertEquals(version + 1, after.getVersion());
    }

    @Test
    void 评分越界返回400() {
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> reviewService.review(1L, 1L, 9, 0));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatusCode());
    }

    @Test
    void 别人的卡返回404() {
        // id=5 属于 user 2，用 user 1 的身份去复习 → 查不到
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> reviewService.review(1L, 5L, 4, 0));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatusCode());
    }

    @Test
    void 版本不一致返回409() {
        Integer version = prepareCard();
        // 带一个对不上的版本号（旧页面 / 被别的请求改过）→ 409
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> reviewService.review(1L, 1L, 4, version + 1));
        assertEquals(HttpStatus.CONFLICT, e.getStatusCode());
    }
}
