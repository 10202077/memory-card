package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/** 今日待复习列表的响应元素：契约的 9 个字段（含乐观锁 version），内部状态不外露；LocalDate 由 Jackson 转 yyyy-MM-dd。 */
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
    /** 乐观锁版本号：复习时原样放进 ReviewRequest.version 带回；与卡当前版本不一致 → 409。 */
    private Integer version;
}
