package com.thy.memorycard.task;

import com.thy.memorycard.service.ReminderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReminderScheduler {
    private final ReminderService reminderService;

    public ReminderScheduler(ReminderService reminderService){
        this.reminderService = reminderService;
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void reminder(){
        reminderService.generateDaily();
    }
}
