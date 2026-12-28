package com.thy.memorycard.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReviewRequest {
    private Integer q;

    /** 复习必传：客户端从 due 列表拿到的版本号；与卡当前版本不一致 → 409。 */
    private Integer version;
}
