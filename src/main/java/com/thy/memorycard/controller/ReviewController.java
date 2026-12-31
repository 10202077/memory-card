package com.thy.memorycard.controller;

import com.thy.memorycard.algorithm.Sm2Result;
import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.dto.CardRequest;
import com.thy.memorycard.dto.ReviewRequest;
import com.thy.memorycard.service.ReviewService;
import com.thy.memorycard.vo.CardVO;
import com.thy.memorycard.vo.DueVO;
import com.thy.memorycard.vo.WeakCardVO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** 卡片接口；身份由 UserContextInterceptor 写入 BaseContext，不从前端取。 */
@RestController
@RequestMapping("/user/card")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService){
        this.reviewService = reviewService;
    }

    /** 复习卡片：q 为空返 400，身份从登录态取。 */
    @PostMapping("/review/{cardId}")
    public Sm2Result review(@PathVariable Long cardId, @RequestBody ReviewRequest request){
        Long userId = BaseContext.getCurrentUserId();
        Integer q = request.getQ();
        Integer version = request.getVersion();
        if (q == null || version == null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return reviewService.review(userId,cardId,q,version);

    }

    /** 今日待复习列表：裸数组，空列表返 []。 */
    @GetMapping("/due")
    public List<DueVO> due(){
        return reviewService.listDue();
    }


    /** 新增卡片，返回完整 CardVO。 */
    @PostMapping
    public CardVO add(@RequestBody CardRequest request){
        Long userId = BaseContext.getCurrentUserId();
        return reviewService.add(userId,request);
    }

    /** 删除卡片：成功返回空对象 {}；不存在或不属于当前用户返 404。 */
    @DeleteMapping("/{cardId}")
    public Map<String, Object> deleteCard(@PathVariable Long cardId){
        reviewService.deleteCard(BaseContext.getCurrentUserId(), cardId);
        return Map.of();
    }

    @PutMapping("/{cardId}")
    public Map<String,Object> updateCard(@PathVariable Long cardId,@RequestBody CardRequest cardRequest){
        Long userId = BaseContext.getCurrentUserId();
        reviewService.updateCard(userId,cardId,cardRequest);
        return Map.of();
    }

    @GetMapping("/weak")
    public List<WeakCardVO> weakCards(){
        return reviewService.weakCards(BaseContext.getCurrentUserId());
    }

    /** 导出我的全部卡片为 Markdown（附件下载，UTF-8）。 */
    @GetMapping("/export")
    public ResponseEntity<byte[]> export() {
        String md = reviewService.exportMarkdown(BaseContext.getCurrentUserId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/markdown; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"memory-card-export.md\"")
                .body(md.getBytes(StandardCharsets.UTF_8));
    }

}
