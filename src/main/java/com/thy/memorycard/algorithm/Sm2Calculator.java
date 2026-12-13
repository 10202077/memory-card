package com.thy.memorycard.algorithm;

import java.time.LocalDate;

/** SM-2：按本次自评分 q 算下次状态。EF 每次都更新（下限 1.3）；q<3 清零重来，否则间隔走 1/6/round(上次×EF)。 */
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
