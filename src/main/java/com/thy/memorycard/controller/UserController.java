package com.thy.memorycard.controller;

import com.thy.memorycard.dto.UserRequest;
import com.thy.memorycard.service.UserService;
import com.thy.memorycard.vo.AuthVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {
    private  final UserService userService;

    public UserController(UserService userService){
        this.userService = userService;
    }

    @PostMapping("/register")
    public AuthVO register(@RequestBody UserRequest req){
        AuthVO register = userService.register(req);
        return register;

    }

    @PostMapping("/login")
    public AuthVO login(@RequestBody UserRequest req){
        AuthVO login = userService.login(req);
        return login;

    }
}
