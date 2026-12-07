package com.thy.memorycard.algorithm;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Sm2CalculatorTest {

    @Test
    void 第一次复习_q4_间隔1天() {
        // 输入：q=4，今天 2026-12-06，repetition=0，interval=0，EF=2.5
        Sm2Result r = Sm2Calculator.calculate(4, LocalDate.of(2026, 12, 6), 0, 0, 2.5);

        assertEquals(1, r.repetition());                            // q>=3 → repetition+1
        assertEquals(1, r.interval());                              // repetition==1 → 间隔 1 天
        assertEquals(2.5, r.easeFactor(), 1e-6);                    // q=4 → EF 不变
        assertEquals(LocalDate.of(2026, 12, 7), r.nextReviewDate()); // 今天 + 1 天
    }

}
