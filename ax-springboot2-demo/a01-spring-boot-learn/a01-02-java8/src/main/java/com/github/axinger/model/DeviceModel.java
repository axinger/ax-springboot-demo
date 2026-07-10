package com.github.axinger.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DeviceModel {
    private String id;
    private String state;
}
