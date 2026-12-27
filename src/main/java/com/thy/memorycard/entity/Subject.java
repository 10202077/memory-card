package com.thy.memorycard.entity;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Subject {
    private Long id;
    private String name;
    /** 归属用户；0 = 公共科目（管理员维护）。 */
    private Long userId;
}
