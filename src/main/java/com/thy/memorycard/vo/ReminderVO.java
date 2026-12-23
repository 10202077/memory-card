package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ReminderVO {
    private Long id;
    private Long cardId;
    private String question;
    private LocalDate reminderTime;
    private Integer status;
}
