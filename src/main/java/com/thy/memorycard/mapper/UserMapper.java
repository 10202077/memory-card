package com.thy.memorycard.mapper;

import com.thy.memorycard.entity.User;
import org.apache.ibatis.annotations.*;

@Mapper
public interface UserMapper {
    /** 按登录名查用户（登录/注册查重用）；不带 user_id，user 表本身没有归属。 */
    @Select("SELECT id, user_name, password, phone, sex, create_time, email, status FROM user WHERE user_name = #{userName}")
    User selectByUserName(@Param("userName") String userName);

    /** 新增用户：只回填自增 id；sex/status 走库默认（null、1）。 */
    @Insert("INSERT INTO user (user_name, password, phone, email, create_time) VALUES (#{userName}, #{password}, #{phone}, #{email}, #{createTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);
}
