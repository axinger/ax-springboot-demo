package com.github.axinger.jackson.model;

import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import lombok.Data;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Data
public class SysPerson3 {

    private String name;
    private int age;
    @JsonDeserialize(using = SysPerson2DetailJsonDeserializer.class)
    private List<SysPerson2Detail> detail;


    @Data
    public static class SysPerson2Detail {
        private String address;
        private String phone;
        private String email;
    }


    public static class SysPerson2DetailJsonDeserializer extends JsonDeserializer<List<SysPerson2Detail>> {

        private static final TypeReference<List<SysPerson2Detail>> TYPE_REF = new TypeReference<>() {
        };

        @Override
        public List<SysPerson2Detail> deserialize(JsonParser p, DeserializationContext ctx) throws IOException {
            // 原生 JSON 数组，直接解析
            if (p.currentToken() == JsonToken.START_ARRAY) {
                return p.readValueAs(TYPE_REF);
            }

            // 字符串类型的 JSON，提取后二次解析
            String value = p.getValueAsString();
            if (value == null || value.trim().isEmpty()) {
                return Collections.emptyList();
            }

            return JsonUtil.DEFAULT.toBean(value, TYPE_REF);
        }
    }

    public static class SysPerson2DetailJsonSerializer extends JsonSerializer<List<SysPerson2Detail>> {

        @Override
        public void serialize(List<SysPerson2Detail> value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else {
                gen.writeString(JsonUtil.DEFAULT.toJson(value));
            }
        }
    }

}
