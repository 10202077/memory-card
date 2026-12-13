package com.thy.memorycard.algorithm;

import java.time.LocalDate;

/** SM-2 复习后的新状态；record 访问器是 r.repetition()，不是 getRepetition()。 */
public record Sm2Result(int repetition, int interval, double easeFactor, LocalDate nextReviewDate) {

}
