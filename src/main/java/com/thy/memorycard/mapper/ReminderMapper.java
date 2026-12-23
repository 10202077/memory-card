package com.thy.memorycard.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ReminderMapper {

    @Insert("INSERT INTO reminder (user_id, card_id, reminder_time, status)\n" +
            "SELECT user_id,c.id,CURDATE(),0\n" +
            "FROM card c\n" +
            "WHERE next_review_date <= CURDATE()\n" +
            "ON DUPLICATE KEY UPDATE reminder.id = reminder.id")
    int generateDaily();
}
