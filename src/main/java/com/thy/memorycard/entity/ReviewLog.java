package com.thy.memorycard.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 复习日志，对应 review_log 表；一次成功复习一条。 */
@Getter
@Setter
public class ReviewLog {
    private Long id;
    private Long cardId;
    private LocalDateTime reviewTime;
    private Integer quality;
    /** SM-2 本次算出的下次间隔，不是距上次复习的实际天数。 */
    private Integer intervalDays;
    private Long userId;
}
