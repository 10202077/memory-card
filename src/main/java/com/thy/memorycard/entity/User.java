package com.thy.memorycard.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;


@Getter
@Setter
public class User {
    private Long id;
    private String userName;
    private String password;
    private String phone;
    private String sex;
    private LocalDateTime createTime;
    private String email;
    private Integer status;
}
