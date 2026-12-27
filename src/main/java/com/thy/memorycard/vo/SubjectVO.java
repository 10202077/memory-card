package com.thy.memorycard.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 科目响应。
 * isPublic 用包装类 Boolean：Lombok 生成 getIsPublic()，Jackson 输出 isPublic；
 * 若写成基本类型 boolean，Lombok 生成 isPublic()，JSON 字段会变成 "public"。
 */
@Getter
@Setter
public class SubjectVO {
    private Long id;
    private String name;
    private Boolean isPublic;
}
