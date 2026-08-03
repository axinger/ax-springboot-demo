package com.github.axinger.jackson.model;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class MorePerson2<U> {

    private String id;
    private String name;

    private transient U ext;

    private transient Map<String, Object> otherProperties = new HashMap<>();

    public void setExt(U ext) {
        this.ext = ext;
        this.otherProperties.clear();
        if (ext != null) {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> map = mapper.convertValue(ext, new TypeReference<>() {
            });
            this.otherProperties.putAll(map);
        }
    }

    @JsonAnySetter
    public void setOtherProperty(String key, Object value) {
        otherProperties.put(key, value);
    }

    @JsonAnyGetter
    public Map<String, Object> getOtherProperties() {
        return otherProperties;
    }
}