package com.thy.memorycard.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRequest {
    private String userName;
    private String password;
    private String phone;
    private String email;
}
