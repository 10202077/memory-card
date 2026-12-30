package com.thy.memorycard.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;

/**
 * 邮件提醒链路集成测试：generateDaily() 提交 → AFTER_COMMIT 监听 → @Async 发送 → mail_log 状态。
 *
 * <p>类上故意不加 @Transactional —— 加了测试回滚不提交，AFTER_COMMIT 监听器根本不会触发。
 *
 * <p>@MockBean 替掉真实 JavaMailSender：测试不连 QQ SMTP、不依赖外部数据。
 * 用例自己造一个带邮箱的测试用户 + 一张今天到期的卡，用完清掉。
 * （副作用：今天其他带邮箱的用户也会被写一条 mail_log，状态 1，不会真发信。）
 */
@SpringBootTest
class ReminderMailFlowTest {

    private static final String TEST_USER = "mailflow_test";
    private static final String TEST_EMAIL = "mailflow_test@example.com";

    @MockBean
    private JavaMailSender javaMailSender;

    @Autowired
    private ReminderService reminderService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long testUserId;

    @BeforeEach
    void 准备测试用户和到期卡() {
        clearInvocations(javaMailSender);
        清理测试数据();
        jdbcTemplate.update("INSERT INTO user (user_name, password, email, create_time, status) VALUES (?, 'x', ?, NOW(), 1)",
                TEST_USER, TEST_EMAIL);
        testUserId = jdbcTemplate.queryForObject("SELECT id FROM user WHERE user_name = ?", Long.class, TEST_USER);
        jdbcTemplate.update("INSERT INTO card (question, user_id, next_review_date) VALUES ('mail-flow-test', ?, CURDATE())", testUserId);
    }

    @AfterEach
    void 清理测试数据() {
        Long uid = null;
        try {
            uid = jdbcTemplate.queryForObject("SELECT id FROM user WHERE user_name = ?", Long.class, TEST_USER);
        } catch (Exception ignored) {
            // 没有旧数据
        }
        if (uid != null) {
            jdbcTemplate.update("DELETE FROM mail_log WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM reminder WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM card WHERE user_id = ?", uid);
            jdbcTemplate.update("DELETE FROM user WHERE id = ?", uid);
        }
    }

    @Test
    void generateDaily_sendsOnceAndMarksSuccess() throws Exception {
        // 第一次：生成今日提醒 → 事务提交后异步发信（Mock 发送器）
        reminderService.generateDaily();

        Integer status = awaitFinalStatus(testUserId);
        assertNotNull(status, "mail_log 里没有测试用户今天的记录");
        assertEquals(1, status, "发送成功后 status 应为 1");
        assertEquals(1, 发往测试邮箱的次数(), "应只发一封");

        // 第二次：重复触发 —— 唯一索引挡住重复插，不重复发
        reminderService.generateDaily();
        Thread.sleep(1500);
        List<Integer> statuses = jdbcTemplate.queryForList(
                "SELECT status FROM mail_log WHERE user_id = ? AND send_time = CURDATE()", Integer.class, testUserId);
        assertEquals(1, statuses.size(), "同一天只能有一条 mail_log");
        assertEquals(1, statuses.get(0), "状态应保持成功");
        assertEquals(1, 发往测试邮箱的次数(), "第二次触发不应再发");
    }

    /** 统计 Mock 发送器被调用中「收件人 = 测试邮箱」的次数。 */
    private int 发往测试邮箱的次数() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, atLeastOnce()).send(captor.capture());
        int count = 0;
        for (SimpleMailMessage m : captor.getAllValues()) {
            if (m.getTo() != null && m.getTo().length > 0 && TEST_EMAIL.equals(m.getTo()[0])) {
                count++;
            }
        }
        return count;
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
