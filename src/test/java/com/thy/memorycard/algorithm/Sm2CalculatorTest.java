package com.thy.memorycard.algorithm;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Sm2CalculatorTest {

    @Test
    void review1_q4_interval1Day() {
        // 输入：q=4，今天 2026-12-06，repetition=0，interval=0，EF=2.5
        Sm2Result r = Sm2Calculator.calculate(4, LocalDate.of(2026, 12, 6), 0, 0, 2.5);

        assertEquals(1, r.repetition());                            // q>=3 → repetition+1
        assertEquals(1, r.interval());                              // repetition==1 → 间隔 1 天
        assertEquals(2.5, r.easeFactor(), 1e-6);                    // q=4 → EF 不变
        assertEquals(LocalDate.of(2026, 12, 7), r.nextReviewDate()); // 今天 + 1 天
    }


    @Test
    void review2_q5_interval6Days() {

        Sm2Result r = Sm2Calculator.calculate(5, LocalDate.of(2026, 12, 6), 1, 1, 2.5);

        assertEquals(2, r.repetition());
        assertEquals(6, r.interval());
        assertEquals(2.6, r.easeFactor(), 1e-6);
        assertEquals(LocalDate.of(2026, 12, 12), r.nextReviewDate());
    }


    @Test
    void review3_q4_interval15Days() {

        Sm2Result r = Sm2Calculator.calculate(4, LocalDate.of(2026, 12, 6), 2, 6, 2.5);

        assertEquals(3, r.repetition());
        assertEquals(15, r.interval());
        assertEquals(2.5, r.easeFactor(), 1e-6);
        assertEquals(LocalDate.of(2026, 12, 21), r.nextReviewDate());
    }


    @Test
    void review4_q2_resetTo1Day() {

        Sm2Result r = Sm2Calculator.calculate(2, LocalDate.of(2026, 12, 6), 3, 15, 2.5);

        assertEquals(0, r.repetition());
        assertEquals(1, r.interval());
        assertEquals(2.18, r.easeFactor(), 1e-6);
        assertEquals(LocalDate.of(2026, 12, 7), r.nextReviewDate());

    }

    /**
     * 连续3次q= 0，ef初始值2.5  today = 2026-12-06
     */
    @Test
    void review5_q0_threeTimes_efFloor() {

        Sm2Result r1 = Sm2Calculator.calculate(0, LocalDate.of(2026, 12, 6), 3, 15, 2.5);
        assertEquals(0, r1.repetition());
        assertEquals(1, r1.interval());
        assertEquals(1.7, r1.easeFactor(), 1e-6);
        assertEquals(LocalDate.of(2026, 12, 7), r1.nextReviewDate());

        Sm2Result r2 = Sm2Calculator.calculate(0, r1.nextReviewDate(), r1.repetition(), r1.interval(), r1.easeFactor());
        assertEquals(0, r2.repetition());
        assertEquals(1, r2.interval());
        assertEquals(1.3, r2.easeFactor(), 1e-6);
        assertEquals(LocalDate.of(2026, 12, 8), r2.nextReviewDate());


        Sm2Result r3 = Sm2Calculator.calculate(0, r2.nextReviewDate(), r2.repetition(), r2.interval(), r2.easeFactor());

        assertEquals(0, r3.repetition());
        assertEquals(1, r3.interval());
        assertEquals(1.3, r3.easeFactor(), 1e-6);
        assertEquals(LocalDate.of(2026, 12, 9), r3.nextReviewDate());

    }

}
