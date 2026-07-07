package com.github.axinger.model.entity;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PermissionOrRoleEntity {
    private String code;
    private String description;
}
