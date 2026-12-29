package com.thy.memorycard.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 邮件提醒链路集成测试：generateDaily() 提交 → AFTER_COMMIT 监听 → @Async 发送 → mail_log 状态。
 * 注意：类上故意不加 @Transactional —— 加了事务不回滚提交，AFTER_COMMIT 监听器根本不会触发。
 */
@SpringBootTest
class ReminderMailFlowTest {

    @Autowired
    private ReminderService reminderService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void generateDaily_sendsOnceAndMarksSuccess() throws Exception {
        // 第一次：生成今日提醒 → 事务提交后异步发信（收件人只有 user 6，邮箱已配）
        reminderService.generateDaily();

        Integer status = awaitFinalStatus(6L);
        assertNotNull(status, "mail_log 里没有 user 6 今天的记录");
        assertEquals(1, status, "发送成功后 status 应为 1");

        // 第二次：重复触发 —— 唯一索引挡住重复插，不重复发
        reminderService.generateDaily();
        Thread.sleep(2000);
        List<Integer> statuses = jdbcTemplate.queryForList(
                "SELECT status FROM mail_log WHERE user_id = 6 AND send_time = CURDATE()", Integer.class);
        assertEquals(1, statuses.size(), "同一天只能有一条 mail_log");
        assertEquals(1, statuses.get(0), "状态应保持成功");
    }

    /** 轮询等异步发送落定（status 从 0 变成 1 或 2），最多 20 秒。 */
    private Integer awaitFinalStatus(Long userId) throws Exception {
        long deadline = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < deadline) {
            List<Integer> list = jdbcTemplate.queryForList(
                    "SELECT status FROM mail_log WHERE user_id = ? AND send_time = CURDATE()", Integer.class, userId);
            if (!list.isEmpty() && list.get(0) != 0) {
                return list.get(0);
            }
            Thread.sleep(500);
        }
        List<Integer> list = jdbcTemplate.queryForList(
                "SELECT status FROM mail_log WHERE user_id = ? AND send_time = CURDATE()", Integer.class, userId);
        return list.isEmpty() ? null : list.get(0);
    }
}
