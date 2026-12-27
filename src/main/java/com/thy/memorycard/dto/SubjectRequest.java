package com.thy.memorycard.dto;

import lombok.Getter;
import lombok.Setter;

/** 科目请求体（新增 / 改名共用）。 */
@Getter
@Setter
public class SubjectRequest {
    private String name;
}
