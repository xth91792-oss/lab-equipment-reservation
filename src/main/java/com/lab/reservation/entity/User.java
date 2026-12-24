package com.lab.reservation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 用户：STUDENT 学生 / TEACHER 老师 / ADMIN 管理员 */
@Data
@TableName("users")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password; // BCrypt 密文，绝不返回给前端
    private String realName;
    private String role;
    private String phone;
    private String college;
    private Integer creditScore;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
