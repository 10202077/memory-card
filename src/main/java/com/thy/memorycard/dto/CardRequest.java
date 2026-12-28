package com.thy.memorycard.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 卡片请求体（新增/编辑共用）：新增只用 question/answer；编辑多一个可选的 nextReviewDate。 */
@Setter
@Getter
public class CardRequest {
    private String question;
    private String answer;
    /** 编辑时传：下次复习日期；不传（null）保持原值。 */
    private LocalDate nextReviewDate;
    private Long subjectId;
}
