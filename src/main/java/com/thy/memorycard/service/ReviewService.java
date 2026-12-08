package com.thy.memorycard.service;

import com.thy.memorycard.algorithm.Sm2Calculator;
import com.thy.memorycard.algorithm.Sm2Result;
import com.thy.memorycard.entity.Card;
import com.thy.memorycard.mapper.CardMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

/**
 * 复习业务：把 SM-2 算法接到真实的卡片数据上。
 *
 * 一次复习 = 查卡 → 算 → 写回：
 *   1. 查这张卡（SQL 条件带 user_id，别人动不了你的卡）
 *   2. 用用户这次的自评分 q，走 SM-2 算出新的复习状态
 *   3. 把新状态写回 card 表
 */
@Service
public class ReviewService {

    private final CardMapper cardMapper;

    public ReviewService(CardMapper cardMapper) {
        this.cardMapper = cardMapper;
    }

    /**
     * 复习一张卡。
     *
     * @param userId 当前登录用户 id（从登录态取，不接受前端传值）
     * @param cardId 被复习的卡片 id
     * @param q     本次回忆的自评分 0~5，<3 视为没答好（SM-2 会清零重来）
     * @return 算出的新复习状态：repetition / interval / easeFactor / nextReviewDate
     */
    public Sm2Result review(Long userId, Long cardId, int q) {
        // 1. 先校验参数：q 不合法属于 400，跟卡片存不存在无关
        if (q < 0 || q > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "评分必须在 0~5 之间");
        }

        // 2. 查卡。SQL 条件带 user_id，查不到 = 卡不存在或不属于当前用户 → 404
        Card card = cardMapper.selectById(cardId, userId);
        if (card == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "卡片不存在");
        }

        // 3. 用卡上的当前状态 + 本次评分，算出新的复习状态
        Sm2Result result = Sm2Calculator.calculate(
                q,
                LocalDate.now(),
                card.getRepetition(),
                card.getReviewInterval(),
                card.getEaseFactor());

        // 4. 把新状态写回这张卡对象，再落库
        card.setRepetition(result.repetition());
        card.setReviewInterval(result.interval());
        card.setEaseFactor(result.easeFactor());
        card.setNextReviewDate(result.nextReviewDate());

        int rows = cardMapper.updateReviewState(card);
        // 查得到却更新不到 = 并发下数据已被删除或改动，与刚才读到的状态不一致
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "复习状态更新失败");
        }

        return result;
    }
}
