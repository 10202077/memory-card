package com.thy.memorycard.service;

import com.thy.memorycard.algorithm.Sm2Calculator;
import com.thy.memorycard.algorithm.Sm2Result;
import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.dto.CardRequest;
import com.thy.memorycard.entity.Card;
import com.thy.memorycard.entity.ReviewLog;
import com.thy.memorycard.mapper.CardMapper;
import com.thy.memorycard.mapper.ReminderMapper;
import com.thy.memorycard.mapper.ReviewLogMapper;
import com.thy.memorycard.mapper.SubjectMapper;
import com.thy.memorycard.vo.*;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 复习业务：查卡 → SM-2 计算 → 写回 → 落日志。 */
@Service
public class ReviewService {

    private static final int MIN_QUALITY = 0;
    private static final int MAX_QUALITY = 5;

    private final CardMapper cardMapper;
    private final ReviewLogMapper reviewLogMapper;
    private final ReminderMapper reminderMapper;
    private final SubjectMapper subjectMapper;

    public ReviewService(CardMapper cardMapper,ReviewLogMapper reviewLogMapper,ReminderMapper reminderMapper,SubjectMapper subjectMapper) {
        this.cardMapper = cardMapper;
        this.reviewLogMapper = reviewLogMapper;
        this.reminderMapper = reminderMapper;
        this.subjectMapper = subjectMapper;
    }

    /** 复习一张卡：q 为 0~5 自评分，<3 时 SM-2 清零重来；身份不接受前端传值。 */
    @Transactional
    public Sm2Result review(Long userId, Long cardId, int q,Integer version) {
        if (q < MIN_QUALITY || q > MAX_QUALITY) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "评分必须在 0~5 之间");
        }

        // 查不到即卡不存在或不属于当前用户 → 404
        Card card = cardMapper.selectById(cardId, userId);
        if (card == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "卡片不存在");
        }

        Sm2Result result = Sm2Calculator.calculate(
                q,
                LocalDate.now(),
                card.getRepetition(),
                card.getReviewInterval(),
                card.getEaseFactor());

        card.setRepetition(result.repetition());
        card.setReviewInterval(result.interval());
        card.setEaseFactor(result.easeFactor());
        card.setNextReviewDate(result.nextReviewDate());
        card.setVersion(version);

        int rows = cardMapper.updateReviewState(card);
        // rows=0：并发下已被删/改，与刚读到的状态不一致
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "复习状态更新失败");
        }

        // 状态写回成功才记日志，失败路径已在上面抛异常
        ReviewLog reviewLog = new ReviewLog();
        reviewLog.setQuality(q);
        reviewLog.setCardId(cardId);
        reviewLog.setReviewTime(LocalDateTime.now());
        reviewLog.setUserId(userId);

        // interval_days 存算法给的下次间隔；实际隔几天由 review_time 在统计里算
        reviewLog.setIntervalDays(result.interval());

        reviewLogMapper.insert(reviewLog);
        reminderMapper.markReviewed(userId,cardId);

        return result;
    }


    /** 今日待复习列表：只搬契约承诺的 8 个字段，空列表返 [] 不是 null。 */
    public List<DueVO> listDue() {
        // copyProperties 按字段名+类型匹配，不一致会静默跳过（改字段时回来核一遍）
        Long userId = BaseContext.getCurrentUserId();
        List<Card> dueCards = cardMapper.findDueCards(userId, LocalDate.now());
        List<DueVO> dueVOList = new ArrayList<>();

        for (Card dueCard : dueCards) {
            DueVO dueVO = new DueVO();
            BeanUtils.copyProperties(dueCard, dueVO);
            dueVOList.add(dueVO);
        }


        return dueVOList;

    }



    /**
     * 新增卡片：question 必填；userId 与两个日期服务端填，新卡当天可复习。
     * @param userId 当前登录用户
     * @param request 卡片请求体
     * @return 新增后的完整卡片（含回填 id 与库默认值）
     */
    public CardVO add(Long userId, CardRequest request){
        String question = normalizeQuestion(request.getQuestion());
        validateSubject(request.getSubjectId(), userId);

        // 两个日期取同一个 today，避免跨午夜时 firstDate 与 nextReviewDate 差一天
        LocalDate today = LocalDate.now();
        Card card = new Card();
        card.setFirstDate(today);
        card.setNextReviewDate(today);
        card.setQuestion(question);
        card.setAnswer(request.getAnswer());
        card.setSubjectId(request.getSubjectId());
        card.setUserId(userId);

        cardMapper.insert(card);

        // 插入后必须再查一次：列默认值 MyBatis 不回填，不查则返回值 null 而库里是 0
        card = cardMapper.selectById(card.getId(), userId);
        // 刚插入却查不到（如并发被删）→ 500，避免 copyProperties 抛 IllegalArgumentException
        if (card == null){
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "新增卡片失败");
        }

        CardVO cardVO = new CardVO();
        BeanUtils.copyProperties(card, cardVO);

        return cardVO;
    }

    /** 问题校验：空/纯空白 → 400；返回去除首尾空白后的问题，新增与编辑共用。 */
    private String normalizeQuestion(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "问题不能为空");
        }
        return raw.trim();
    }

    /** 科目校验：传了 id 就必须是自己可用的（自己的或公共的），否则 → 400；不传（null）跳过。 */
    private void validateSubject(Long subjectId, Long userId) {
        if (subjectId == null) {
            return;
        }
        if (subjectMapper.selectUsableById(subjectId, userId) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "科目不存在或不可用");
        }
    }

    public List<DailyStatVO> dailyStats(Long userId){
        return reviewLogMapper.dailyStats(userId);
    }


    /** 评分分布：0~5 全量返回，无记录补 0，按评分升序（顺序由循环保证，不用 map 的遍历顺序）。 */
    public List<QualityStatVO> qualityStats(Long userId){
        List<QualityStatVO> qualityStatVOS = reviewLogMapper.qualityStats(userId);

        Map<Integer, Long> map = new HashMap<>();
        for (QualityStatVO qualityStatVO : qualityStatVOS) {
            map.put(qualityStatVO.getQuality(), qualityStatVO.getCount());
        }

        List<QualityStatVO> result = new ArrayList<>();
        for (int i = MIN_QUALITY; i <= MAX_QUALITY; i++) {
            QualityStatVO qualityStatVO = new QualityStatVO();
            qualityStatVO.setQuality(i);
            qualityStatVO.setCount(map.getOrDefault(i, 0L));
            result.add(qualityStatVO);
        }

        return result;
    }


    /**
     * 当前连续复习天数
     * @param userId
     * @return
     */
    public StreakVO streakStats(Long userId){
        List<LocalDate> dates = reviewLogMapper.streak(userId);
        int streak = 0;
        if (!dates.isEmpty() && !dates.get(0).isBefore(LocalDate.now().minusDays(1))) {
            streak = 1;
            for (int i = 1; i < dates.size(); i++) {
                if (!dates.get(i).equals(dates.get(i-1).minusDays(1))) {
                    break;
                }
                streak++;
            }
        }
        StreakVO streakVO = new StreakVO();
        streakVO.setStreak(streak);
        return streakVO;
    }

    /** 删卡：一条 DELETE 同时做完存在+归属校验，rows==0 统一 404；review_log 保留不删。 */
    public void deleteCard(Long userId, Long cardId) {
        int rows = cardMapper.deleteByIdAndUserId(cardId, userId);
        if (rows == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "卡片不存在");
        }
    }

    /**
     * 编辑卡片
     * @param userId 当前登录用户
     * @param cardId 卡片 id
     * @param request 卡片请求体
     */
    public void updateCard(Long userId,Long cardId,CardRequest request){
        String question = normalizeQuestion(request.getQuestion());
        LocalDate nextReviewDate = request.getNextReviewDate();
        if (nextReviewDate != null && nextReviewDate.isBefore(LocalDate.now()) ){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "下次复习日期不能早于今天");
        }
        validateSubject(request.getSubjectId(), userId);

        Card card = new Card();
        // copyProperties 已带出 answer/nextReviewDate/subjectId；question 用 trim 后的结果覆盖
        BeanUtils.copyProperties(request,card);
        card.setQuestion(question);
        card.setUserId(userId);
        card.setId(cardId);

        int rows = cardMapper.updateContent(card);
        if (rows == 0){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"卡片不存在");
        }
    }

    /**
     * 薄弱点专项队列
     */

    public List<WeakCardVO> weakCards(Long userId){
        return reviewLogMapper.weakCards(userId);
    }

    /**
     * 导出当前用户全部卡片为 Markdown：按科目分组，未挂科目的归「未分类」组。
     */
    public String exportMarkdown(Long userId) {
        List<ExportCardVO> cards = cardMapper.selectForExport(userId);
        StringBuilder sb = new StringBuilder();
        sb.append("# memory-card 导出\n\n");
        sb.append("共 ").append(cards.size()).append(" 张卡片\n\n");
        String current = null;
        for (ExportCardVO c : cards) {
            String subject = c.getSubjectName() == null ? "未分类" : c.getSubjectName();
            if (!subject.equals(current)) {
                current = subject;
                sb.append("## ").append(subject).append("\n\n");
            }
            sb.append("### ").append(c.getQuestion() == null ? "" : c.getQuestion()).append("\n\n");
            String answer = c.getAnswer();
            sb.append(answer == null || answer.isBlank() ? "（暂无答案）" : answer).append("\n\n");
            sb.append("- 下次复习：").append(c.getNextReviewDate()).append("\n\n");
        }
        return sb.toString();
    }

}
