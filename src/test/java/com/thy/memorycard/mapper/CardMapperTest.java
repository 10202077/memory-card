package com.thy.memorycard.mapper;

import com.thy.memorycard.entity.Card;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class CardMapperTest {

    @Autowired
    private CardMapper cardMapper;

    @Test
    void 查今天到期的卡() {
        List<Card> cards = cardMapper.findDueCards(1L, LocalDate.of(2026, 12, 7));

        Set<Long> ids = new HashSet<>();

        for (Card c : cards) {
            ids.add(c.getId());
        }
        assertEquals(3, cards.size());          // 数量对
        assertEquals(Set.of(1L, 2L, 4L), ids);  // 内容对（顺序无关）

    }

    @Test
    void 更新复习状态() {
        Card c = new Card();
        c.setId(1L);
        c.setUserId(1L);
        c.setRepetition(2);
        c.setReviewInterval(6);
        c.setEaseFactor(2.6);
        c.setNextReviewDate(LocalDate.of(2026, 12, 13));
        int rows = cardMapper.updateReviewState(c);


        assertEquals(1, rows);
    }

    @Test
    void 防止越权(){
        Card c = new Card();
        c.setId(5L);
        c.setUserId(1L);
        c.setRepetition(2);
        c.setReviewInterval(6);
        c.setEaseFactor(2.6);
        c.setNextReviewDate(LocalDate.of(2026, 12, 13));
        int rows = cardMapper.updateReviewState(c);


        assertEquals(0, rows);
    }

}