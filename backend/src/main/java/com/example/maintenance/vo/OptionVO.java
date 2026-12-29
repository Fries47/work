package com.example.maintenance.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通用下拉选项
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OptionVO {
    private Long id;
    private String label;
}
