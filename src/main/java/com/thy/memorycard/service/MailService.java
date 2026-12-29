package com.thy.memorycard.service;


import com.thy.memorycard.mapper.MailLogMapper;
import com.thy.memorycard.vo.MailRecipientVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class MailService {
    private static final String MAIL_SUBJECT = "复习提醒";
    private static final String MAIL_CONTENT = "今天你有待复习的卡片";

    private final MailLogMapper mailLogMapper;
    private final JavaMailSender javaMailSender;


    @Value("${spring.mail.username}")
    private String from;

    public MailService(MailLogMapper mailLogMapper,JavaMailSender javaMailSender){
        this.javaMailSender = javaMailSender;
        this.mailLogMapper = mailLogMapper;
    }

    @Async
    public void sendDaily(){
        List<MailRecipientVO> mailRecipientVOS = mailLogMapper.selectTodayRecipients();
        for (MailRecipientVO mailRecipientVO : mailRecipientVOS) {
            try {
                sendTo(mailRecipientVO);
            }catch (Exception e){
                // 单个用户出现意外异常时不中断其余用户的发送
                log.warn("发送复习提醒失败，userId={}", mailRecipientVO.getUserId(), e);
            }
        }
    }

    /**
     * 先插入当日发送记录占位（撞唯一索引说明今天已发过，跳过），再发送并在失败时重试。
     */
    private void sendTo(MailRecipientVO mailRecipientVO){
        Long userId = mailRecipientVO.getUserId();
        try {
            mailLogMapper.insert(userId, MAIL_CONTENT);
        }catch (DuplicateKeyException e){
            return;
        }

        SimpleMailMessage simpleMailMessage = buildMessage(mailRecipientVO.getEmail());
        if (trySend(userId, simpleMailMessage)) {
            return;
        }
        // 首次失败后最多重试3次：每次重试前由 claimRetry 原子抢占，抢占失败说明次数已用完
        while (mailLogMapper.claimRetry(userId) == 1){
            if (trySend(userId, simpleMailMessage)) {
                return;
            }
        }
    }

    private SimpleMailMessage buildMessage(String to){
        SimpleMailMessage simpleMailMessage = new SimpleMailMessage();
        simpleMailMessage.setTo(to);
        simpleMailMessage.setFrom(from);
        simpleMailMessage.setSubject(MAIL_SUBJECT);
        simpleMailMessage.setText(MAIL_CONTENT);
        return simpleMailMessage;
    }

    /**
     * 发送并记录结果：成功记 status=1，失败记 status=2，供下一次 claimRetry 抢占重试。
     * 仅捕获发送本身的异常，避免标记失败时的数据库异常被误判为发送失败而重复发送。
     */
    private boolean trySend(Long userId, SimpleMailMessage simpleMailMessage){
        try {
            javaMailSender.send(simpleMailMessage);
        }catch (Exception e){
            mailLogMapper.markFailed(userId);
            return false;
        }
        mailLogMapper.markSuccess(userId);
        return true;
    }


}
