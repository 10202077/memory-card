package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 导出用：卡片内容 + 所属科目名（没挂科目为 null）。 */
@Getter
@Setter
public class ExportCardVO {
    private String question;
    private String answer;
    private String subjectName;
    private LocalDate nextReviewDate;
}
