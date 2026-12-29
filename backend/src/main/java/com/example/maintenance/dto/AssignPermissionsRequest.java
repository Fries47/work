package com.example.maintenance.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class AssignPermissionsRequest {

    @NotEmpty(message = "权限ID列表不能为空")
    private List<Long> permissionIds;
}
