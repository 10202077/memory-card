package com.thy.memorycard.controller;

import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.service.ReminderService;
import com.thy.memorycard.vo.ReminderVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/reminders")
public class ReminderController {
    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService){
        this.reminderService = reminderService;
    }

    /**
     * 查看今日提醒。
     *
     * @param status 提醒状态筛选（0-未读，1-已读，2-已复习）；不传时默认查询未读
     * @return 今日提醒列表
     */
    @GetMapping
    public List<ReminderVO> listToday(@RequestParam(required = false) Integer status) {
        return reminderService.listToday(BaseContext.getCurrentUserId(), status);
    }


    /** 标记提醒为已读：成功返回空对象 {}；不存在或不属于当前用户返 404。 */
    @PostMapping("/{id}/read")
    public Map<String, Object> markRead(@PathVariable Long id) {
        reminderService.markRead(BaseContext.getCurrentUserId(), id);
        return Map.of();
    }

}
