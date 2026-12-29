package com.thy.memorycard.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class MailLog {
    private Long id;
    private Long userId;
    private LocalDate sendTime;
    private Integer status;
    private String content;
    private Integer retryCount;
}
