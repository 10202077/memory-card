package com.thy.memorycard.controller;

import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.dto.SubjectRequest;
import com.thy.memorycard.service.SubjectService;
import com.thy.memorycard.vo.SubjectVO;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 科目接口：身份由拦截器写进 BaseContext，不从路径/参数取。 */
@RestController
@RequestMapping("/user/subjects")
public class SubjectController {
    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    /** 科目列表：公共 + 自己的，裸数组。 */
    @GetMapping
    public List<SubjectVO> list() {
        return subjectService.list(BaseContext.getCurrentUserId());
    }

    /** 新增科目：返回完整 SubjectVO。 */
    @PostMapping
    public SubjectVO create(@RequestBody SubjectRequest request) {
        return subjectService.create(BaseContext.getCurrentUserId(), request);
    }

    /** 改名：成功返回 {}。 */
    @PutMapping("/{id}")
    public Map<String, Object> rename(@PathVariable Long id, @RequestBody SubjectRequest request) {
        subjectService.rename(BaseContext.getCurrentUserId(), id, request);
        return Map.of();
    }

    /** 删除：成功返回 {}。 */
    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        subjectService.delete(BaseContext.getCurrentUserId(), id);
        return Map.of();
    }
}
