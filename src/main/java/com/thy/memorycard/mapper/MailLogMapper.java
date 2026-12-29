package com.thy.memorycard.mapper;

import com.thy.memorycard.vo.MailRecipientVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MailLogMapper {

    /**
     * 今天要发邮件的人：今天有 reminder 且 user.email 非空的用户（去重，按 id 排序）。
     */
    @Select("SELECT DISTINCT u.id AS userId, u.email AS email\n" +
            "FROM reminder r JOIN user u ON u.id = r.user_id\n" +
            "WHERE r.reminder_time = CURDATE() AND u.email IS NOT NULL AND u.email <> ''\n" +
            "ORDER BY u.id")
    List<MailRecipientVO> selectTodayRecipients();

    /**
     * 插入发送记录占位：status=0（发送中）、retry_count=0。
     * 撞唯一索引 (user_id, send_time) 时抛 DuplicateKeyException，由调用方捕获表示「今天已发过」。
     */
    @Insert("INSERT INTO mail_log (user_id, send_time, status, content, retry_count) VALUES (#{userId}, CURDATE(), 0, #{content}, 0)")
    int insert(@Param("userId") Long userId, @Param("content") String content);

    /** 发送成功：status 改 1。 */
    @Update("UPDATE mail_log SET status = 1 WHERE user_id = #{userId} AND send_time = CURDATE()")
    int markSuccess(@Param("userId") Long userId);

    /** 发送失败：status 改 2。 */
    @Update("UPDATE mail_log SET status = 2 WHERE user_id = #{userId} AND send_time = CURDATE()")
    int markFailed(@Param("userId") Long userId);

    /**
     * 重试抢占：只有 status=2（失败）且 retry_count<3 时，才能把状态改回 0 并把 retry_count+1。
     * 返回 1 表示抢到本次重试，返回 0 表示别处在重试或次数已用完。
     */
    @Update("UPDATE mail_log SET status = 0, retry_count = retry_count + 1 WHERE user_id = #{userId} AND send_time = CURDATE() AND status = 2 AND retry_count < 3")
    int claimRetry(@Param("userId") Long userId);
}
