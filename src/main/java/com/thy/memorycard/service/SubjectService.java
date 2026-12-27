package com.thy.memorycard.service;

import com.thy.memorycard.dto.SubjectRequest;
import com.thy.memorycard.entity.Subject;
import com.thy.memorycard.mapper.SubjectMapper;
import com.thy.memorycard.vo.SubjectVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class SubjectService {
    private static final int MAX_NAME_LENGTH = 32;

    private final SubjectMapper subjectMapper;

    public SubjectService(SubjectMapper subjectMapper){
        this.subjectMapper = subjectMapper;
    }
    public List<SubjectVO> list(Long currentUserId) {
        return subjectMapper.listVisible(currentUserId);
    }

    /**
     * 新增科目
     * @param currentUserId 当前登录用户（0 视为公共科目）
     * @param request 科目请求体
     * @return 新增后的完整科目（含回填 id）
     */
    public SubjectVO create(Long currentUserId, SubjectRequest request) {
        String name = normalizeName(request.getName());

        // 与自己已有科目或公共科目重名 → 409（excludeId 传 0：没有 id 为 0 的科目，等于不排除）
        if (subjectMapper.countName(currentUserId, name, 0L) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "科目名字重复");
        }

        Subject subject = new Subject();
        subject.setName(name);
        subject.setUserId(currentUserId);
        // insert 通过 useGeneratedKeys 回填 subject.id，必须在插入后再取
        subjectMapper.insert(subject);

        SubjectVO subjectVO = new SubjectVO();
        subjectVO.setId(subject.getId());
        subjectVO.setName(name);
        subjectVO.setIsPublic(false);
        return subjectVO;
    }

    /** 名称校验：空/超长 → 400；返回去除首尾空白后的名称，新增与改名共用。 */
    private String normalizeName(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "科目名称不可为空");
        }
        String name = raw.trim();
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "科目名称不可超过32字符");
        }
        return name;
    }

    /**
     * 修改科目名
     * @param userId 当前登录用户
     * @param id 科目 id
     * @param request 科目请求体
     */
    public void rename(Long userId, Long id, SubjectRequest request) {
        String name = normalizeName(request.getName());

        // 存在且归属本人（公共/别人的/不存在 → 404）
        Subject subject = subjectMapper.selectOwnedById(id, userId);
        if (subject == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "科目不存在");
        }
        // 名称未变：幂等直接返回，省去重名查询与更新
        if (name.equals(subject.getName())) {
            return;
        }

        // 与自己已有科目或公共科目重名 → 409（排除自身 id）
        if (subjectMapper.countName(userId, name, id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "科目名字重复");
        }

        try {
            // rows = 0 说明并发下科目已被删除或归属变化，按不存在处理
            if (subjectMapper.updateName(id, userId, name) == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "科目不存在");
            }
        } catch (DuplicateKeyException e) {
            // 并发改名为同一名称：由唯一索引 (user_id, name) 兜底，转为 409
            throw new ResponseStatusException(HttpStatus.CONFLICT, "科目名字重复");
        }
    }

    /**
     * 删除科目：仅本人科目可删；先解绑该用户挂在该科目下的卡片（置为未分类），再删科目。
     * @param userId 当前登录用户
     * @param id 科目 id
     */
    @Transactional
    public void delete(Long userId, Long id) {
        // 先解绑卡片，避免外键约束阻塞删除
        subjectMapper.clearCardSubject(id, userId);

        // rows = 0 说明科目不存在或非本人 → 404（抛异常回滚上面的解绑）
        if (subjectMapper.deleteByIdAndUserId(id, userId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "科目不存在");
        }
    }
}
