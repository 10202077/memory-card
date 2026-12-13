package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 新增卡片的响应体：字段同 DueVO 但语义不同，不复用；subjectId/tags 一期恒为 null。 */
@Getter
@Setter
public class CardVO {
    private Long id;
    private String question;
    private String answer;
    private LocalDate firstDate;
    private LocalDate nextReviewDate;
    private Integer repetition;
    private Long subjectId;
    private String tags;
}
