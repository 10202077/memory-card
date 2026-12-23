package com.thy.memorycard.service;

import com.thy.memorycard.mapper.ReminderMapper;
import org.springframework.stereotype.Service;

@Service
public class ReminderService {
    private final ReminderMapper reminderMapper;

    public ReminderService(ReminderMapper reminderMapper){
        this.reminderMapper = reminderMapper;
    }

    public int generateDaily(){
        return reminderMapper.generateDaily();
    }
}
