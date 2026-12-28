package com.thy.memorycard.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * 卡片实体，对应数据库 card 表。
 * 可空列一律用包装类（Integer / Double），基本类型装不了 null。
 */
@Getter
@Setter
public class Card {

    private Long id;

    private String question;

    private String answer;

    private Long userId;

    private LocalDate nextReviewDate;

    private LocalDate firstDate;

    private Integer reviewInterval;

    private Double easeFactor;

    private Integer repetition;

    private Long subjectId;

    private String tags;

    /** 乐观锁版本号：初始 0，每次复习成功 +1；复习时 WHERE 比对客户端带回的旧版本号。 */
    private Integer version;
}
