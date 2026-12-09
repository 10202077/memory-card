package com.thy.memorycard.controller;

import com.thy.memorycard.algorithm.Sm2Result;
import com.thy.memorycard.common.BaseContext;
import com.thy.memorycard.dto.ReviewRequest;
import com.thy.memorycard.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/user/card")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService){
        this.reviewService = reviewService;
    }

    @PostMapping("/review/{cardId}")
    public Sm2Result review(@PathVariable Long cardId, @RequestBody ReviewRequest request){
        Long userId = BaseContext.getCurrentUserId();
        Integer q = request.getQ();
        if (q == null){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        return reviewService.review(userId,cardId,q);

    }

}
