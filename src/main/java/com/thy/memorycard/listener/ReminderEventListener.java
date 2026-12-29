package com.thy.memorycard.listener;

import com.thy.memorycard.event.ReminderGeneratedEvent;
import com.thy.memorycard.service.MailService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReminderEventListener {
    private final MailService mailService;

    public ReminderEventListener(MailService mailService){
        this.mailService = mailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReminderGenerated(ReminderGeneratedEvent event){
        mailService.sendDaily();
    }
}
