package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class WeakCardVO {
    private Long id;
    private String question;
    private String answer;
    private Integer recentLowCount;
    private Integer lastQuality;
    private LocalDateTime lastReviewTime;
}
