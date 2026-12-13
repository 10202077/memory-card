package com.thy.memorycard.dto;

import lombok.Getter;
import lombok.Setter;

/** 新增卡片请求体：question 必填，answer 可空；userId 与日期服务端填。 */
@Setter
@Getter
public class CardRequest {
    private String question;
    private String answer;
}
