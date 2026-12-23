package com.thy.memorycard.mapper;

import com.thy.memorycard.vo.ReminderVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ReminderMapper {

    @Insert("INSERT INTO reminder (user_id, card_id, reminder_time, status)\n" +
            "SELECT user_id,c.id,CURDATE(),0\n" +
            "FROM card c\n" +
            "WHERE next_review_date <= CURDATE()\n" +
            "ON DUPLICATE KEY UPDATE reminder.id = reminder.id")
    int generateDaily();

    @Select("SELECT r.id,r.card_id,c.question,r.reminder_time,r.status FROM reminder r JOIN card c ON c.id = r.card_id AND c.user_id = r.user_id\n" +
            "WHERE r.user_id = #{userId} AND r.reminder_time = CURDATE() AND r.status = #{status} ORDER BY r.id")
    List<ReminderVO> listToday(@Param("userId") Long userId,@Param("status") Integer status);

    /**
     * 标记指定用户某条提醒为已读（status 由 0 改为 1）。
     *
     * @param id     提醒记录 ID
     * @param userId 所属用户 ID，用于做归属校验，避免越权修改他人提醒
     * @return 受影响行数；记录不存在、不属于该用户或已非未读状态时返回 0
     */
    @Update("update reminder SET `status` = 1 WHERE user_id = #{userId} AND id = #{id} AND `status` = 0")
    int markRead(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 查询指定用户某条提醒的当前状态。
     *
     * @param id     提醒记录 ID
     * @param userId 所属用户 ID，用于做归属校验，避免越权读取他人提醒
     * @return 提醒状态（0-未读，1-已读，2-已复习）；记录不存在时返回 null
     */
    @Select("SELECT status FROM reminder WHERE user_id = #{userId} AND id = #{id}")
    Integer selectStatus(@Param("id") Long id, @Param("userId") Long userId);

    @Update("update reminder SET `status` = 2 WHERE user_id = #{userId} AND card_id = #{cardId} AND reminder_time = CURDATE() AND status IN (0,1)")
    int markReviewed(@Param("userId") Long userId, @Param("cardId") Long cardId);
}
