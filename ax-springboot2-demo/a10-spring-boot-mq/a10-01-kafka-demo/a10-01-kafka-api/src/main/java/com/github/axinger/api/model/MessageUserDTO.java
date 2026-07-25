package com.github.axinger.api.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageUserDTO implements Serializable {

    /** 事件唯一标识（UUID），用于消费者幂等去重 */
    private String eventId;

    /** 事件模式版本，非向后兼容变更时递增 */
    private String schemaVersion;

    private String guild;

    private String name;

    private int age;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date currentTime;

    /**
     * 工厂方法：自动生成 eventId 与 schemaVersion
     */
    public static MessageUserDTO of(String guild, String name, int age) {
        MessageUserDTO dto = new MessageUserDTO();
        dto.setEventId(UUID.randomUUID().toString());
        dto.setSchemaVersion("v1");
        dto.setGuild(guild);
        dto.setName(name);
        dto.setAge(age);
        dto.setCurrentTime(new Date());
        return dto;
    }
}
