package com.thy.memorycard.service;

import com.thy.memorycard.event.ReminderGeneratedEvent;
import com.thy.memorycard.mapper.ReminderMapper;
import com.thy.memorycard.vo.ReminderVO;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ReminderService {
    private final ReminderMapper reminderMapper;
    private final ApplicationEventPublisher applicationEventPublisher;

    public ReminderService(ReminderMapper reminderMapper,ApplicationEventPublisher applicationEventPublisher){
        this.reminderMapper = reminderMapper;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Transactional
    public int generateDaily(){
        int rows = reminderMapper.generateDaily();
        applicationEventPublisher.publishEvent(new ReminderGeneratedEvent());

        return rows;

    }

    public List<ReminderVO> listToday(Long userId, Integer status) {
        // 未指定状态时默认查询未读提醒
        int targetStatus = status == null ? 0 : status;
        if (targetStatus < 0 || targetStatus > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status 取值范围为 0、1、2");
        }
        return reminderMapper.listToday(userId, targetStatus);
    }

    /**
     * 标记提醒为已读；幂等操作，已读/已复习（status 为 1/2）时同样视为成功。
     * 提醒不存在或不属于该用户时返回 404。
     *
     * @param userId 当前登录用户 ID
     * @param id     提醒记录 ID
     */
    public void markRead(Long userId, Long id) {
        // 快路径：未读 -> 已读成功，直接返回，避免多余的状态查询
        if (reminderMapper.markRead(id, userId) > 0) {
            return;
        }
        // 慢路径：未更新到行，区分「记录不存在/不属于该用户」与「已读/已复习」
        if (reminderMapper.selectStatus(id, userId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "提醒不存在");
        }
    }
}
