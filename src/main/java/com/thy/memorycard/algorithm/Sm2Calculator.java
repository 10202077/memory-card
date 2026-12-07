package com.thy.memorycard.algorithm;

import java.time.LocalDate;

/**
 * SM-2 间隔重复算法：根据本次自评质量分 q，算出卡片的下一次复习状态。
 *
 * <p>规则：
 * <ol>
 *   <li>EF 每次都更新：EF' = EF + (0.1 - (5-q) * (0.08 + (5-q) * 0.02))，下限 1.3</li>
 *   <li>q &lt; 3（没答好）：repetition 清零，间隔重置为 1 天</li>
 *   <li>q &gt;= 3（答好了）：repetition + 1，间隔走三分支 —— 1 天 / 6 天 / round(上次间隔 × EF)</li>
 *   <li>下次复习日 = 今天 + 间隔</li>
 * </ol>
 *
 * <p>EF 变化量速查（代码用公式，这张表方便对账）：
 * <pre>
 * q:     5      4      3      2      1      0
 * EF: +0.10   0.00  -0.14  -0.32  -0.54  -0.80
 * </pre>
 */
public class Sm2Calculator {

    /** EF 下限：再难记的卡，间隔放大倍数也不低于 1.3 */
    private static final double MIN_EASE_FACTOR = 1.3;

    /** q 低于这个值就算"没答好"，清零重来 */
    private static final int PASS_QUALITY = 3;

    public static Sm2Result calculate(int q, LocalDate today, int repetition, int interval, double ef) {
        // 1. EF 每次都更新，不管这次答没答好
        double newEf = ef + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02));
        newEf = Math.max(MIN_EASE_FACTOR, newEf);

        // 2. 答好了 repetition+1，没答好清零
        int newRep = (q >= PASS_QUALITY) ? repetition + 1 : 0;

        // 3. 定间隔：没答好直接重置为 1 天；答好了按 repetition 走三分支
        int newInterval;
        if (q < PASS_QUALITY) {
            newInterval = 1;
        } else if (newRep == 1) {
            newInterval = 1;
        } else if (newRep == 2) {
            newInterval = 6;
        } else {
            newInterval = (int) Math.round(interval * newEf);
        }

        // 4. 下次复习日
        LocalDate next = today.plusDays(newInterval);

        return new Sm2Result(newRep, newInterval, newEf, next);
    }
}
