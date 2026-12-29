package com.example.maintenance.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserSaveRequest {

    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 创建时必填；修改时为空表示不修改密码 */
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{6,}$", message = "密码长度至少6位且必须同时包含字母和数字")
    private String password;

    private String nickname;

    @Email(message = "邮箱格式不正确")
    private String email;

    private String phone;
    private Integer status;
}
