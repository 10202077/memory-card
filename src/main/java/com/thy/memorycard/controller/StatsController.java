package com.thy.memorycard.controller;

import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.service.ReviewService;
import com.thy.memorycard.vo.DailyStatVO;
import com.thy.memorycard.vo.QualityStatVO;
import com.thy.memorycard.vo.StreakVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/user/stats")
public class StatsController {
    private final ReviewService reviewService;

    public StatsController(ReviewService reviewService){
        this.reviewService = reviewService;
    }


    /** 按日复习次数；身份从登录态取，不接受前端传值。 */
    @GetMapping("/daily")
    public List<DailyStatVO> dailyStats(){
        return reviewService.dailyStats(BaseContext.getCurrentUserId());
    }


    /** 评分分布统计：0~5 各评分的复习次数，升序、缺失补 0。 */
    @GetMapping("/quality")
    public List<QualityStatVO> qualityStats(){
        return reviewService.qualityStats(BaseContext.getCurrentUserId());
    }

    @GetMapping("/streak")
    public StreakVO streak(){
        return reviewService.streakStats(BaseContext.getCurrentUserId());
    }
}
