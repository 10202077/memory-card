package com.thy.memorycard.service;

import com.thy.memorycard.algorithm.Sm2Calculator;
import com.thy.memorycard.algorithm.Sm2Result;
import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.dto.CardRequest;
import com.thy.memorycard.entity.Card;
import com.thy.memorycard.mapper.CardMapper;
import com.thy.memorycard.vo.CardVO;
import com.thy.memorycard.vo.DueVO;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 复习业务：查卡 → SM-2 计算 → 写回。 */
@Service
public class ReviewService {

    private final CardMapper cardMapper;

    public ReviewService(CardMapper cardMapper) {
        this.cardMapper = cardMapper;
    }

    /** 复习一张卡：q 为 0~5 自评分，<3 时 SM-2 清零重来；身份不接受前端传值。 */
    public Sm2Result review(Long userId, Long cardId, int q) {
        if (q < 0 || q > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "评分必须在 0~5 之间");
        }

        // 查不到即卡不存在或不属于当前用户 → 404
        Card card = cardMapper.selectById(cardId, userId);
        if (card == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "卡片不存在");
        }

        Sm2Result result = Sm2Calculator.calculate(
                q,
                LocalDate.now(),
                card.getRepetition(),
                card.getReviewInterval(),
                card.getEaseFactor());

        card.setRepetition(result.repetition());
        card.setReviewInterval(result.interval());
        card.setEaseFactor(result.easeFactor());
        card.setNextReviewDate(result.nextReviewDate());

        int rows = cardMapper.updateReviewState(card);
        // rows=0：并发下已被删/改，与刚读到的状态不一致
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "复习状态更新失败");
        }

        return result;
    }


    /** 今日待复习列表：只搬契约承诺的 8 个字段，空列表返 [] 不是 null。 */
    public List<DueVO> listDue() {
        // copyProperties 按字段名+类型匹配，不一致会静默跳过（改字段时回来核一遍）
        Long userId = BaseContext.getCurrentUserId();
        List<Card> dueCards = cardMapper.findDueCards(userId, LocalDate.now());
        List<DueVO> dueVOList = new ArrayList<>();

        for (Card dueCard : dueCards) {
            DueVO dueVO = new DueVO();
            BeanUtils.copyProperties(dueCard, dueVO);
            dueVOList.add(dueVO);
        }


        return dueVOList;

    }



    /** 新增卡片：question 必填；userId 与两个日期服务端填，新卡当天可复习。 */
    public CardVO add(Long userId, CardRequest request){
        if (request.getQuestion() == null || request.getQuestion().trim().isEmpty()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"问题不能为空");
        }

        Card card = new Card();
        card.setFirstDate(LocalDate.now());
        card.setNextReviewDate(LocalDate.now());
        card.setQuestion(request.getQuestion());
        card.setAnswer(request.getAnswer());
        card.setUserId(userId);

        cardMapper.insert(card);

        // 插入后必须再查一次：列默认值 MyBatis 不回填，不查则返回值 null 而库里是 0
        card = cardMapper.selectById(card.getId(), userId);

        CardVO cardVO = new CardVO();
        BeanUtils.copyProperties(card, cardVO);

        return cardVO;
    }
}
