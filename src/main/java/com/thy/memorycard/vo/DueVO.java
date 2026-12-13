package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 今日待复习列表的响应元素：契约的 8 个字段，内部状态不外露；LocalDate 由 Jackson 转 yyyy-MM-dd。 */
@Getter
@Setter
public class DueVO {
    private Long id;
    private String question;
    private String answer;
    private LocalDate firstDate;
    private LocalDate nextReviewDate;
    private Integer repetition;
    private Long subjectId;
    private String tags;
}
