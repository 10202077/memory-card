package com.thy.memorycard.service;

import com.thy.memorycard.common.JwtUtil;
import com.thy.memorycard.dto.UserRequest;
import com.thy.memorycard.entity.User;
import com.thy.memorycard.mapper.UserMapper;
import com.thy.memorycard.vo.AuthVO;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class UserService {
    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper,JwtUtil jwtUtil){
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 注册
     * @param req
     * @return
     */
    public AuthVO register(UserRequest req){
        String userName = req.getUserName();
        String password = req.getPassword();
        if (userName == null || password == null || userName.trim().isEmpty() || password.trim().isEmpty()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请输入用户名或密码");
        }

        User user = userMapper.selectByUserName(userName);
        if (user != null){
            throw new ResponseStatusException(HttpStatus.CONFLICT,"用户名已存在");
        }

        user = new User();

        BeanUtils.copyProperties(req,user);
        user.setPassword(passwordEncoder.encode(password));
        user.setCreateTime(LocalDateTime.now());

        userMapper.insert(user);

        return new AuthVO(jwtUtil.generate(user.getId()),user.getUserName());

    }

    /**
     * 登录
     */
    public AuthVO login(UserRequest req){
        String userName = req.getUserName();
        String password = req.getPassword();
        if (userName == null || password == null || userName.trim().isEmpty() || password.trim().isEmpty()){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请输入用户名或密码");
        }

        User user = userMapper.selectByUserName(userName);
        if (user == null || !passwordEncoder.matches(req.getPassword(),user.getPassword())){
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"用户名或密码错误");
        }

        return new AuthVO(jwtUtil.generate(user.getId()),user.getUserName());

    }



}
