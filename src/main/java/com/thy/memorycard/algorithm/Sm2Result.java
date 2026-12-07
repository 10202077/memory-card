package com.thy.memorycard.algorithm;

import java.time.LocalDate;

/**
 * SM-2 一次复习后的新状态。
 *
 * <p>record 是 Java 16+ 的数据类：编译器自动生成构造器、同名访问方法、equals/hashCode/toString。
 * 访问时用 {@code r.repetition()}，不是 {@code r.getRepetition()}。
 */
public record Sm2Result(int repetition, int interval, double easeFactor, LocalDate nextReviewDate) {

}
