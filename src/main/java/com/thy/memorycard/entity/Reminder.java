package com.thy.memorycard.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class Reminder {
    private Long id;
    private Long userId;
    private Long cardId;
    private LocalDate reminderTime;
    private Integer status;
}
