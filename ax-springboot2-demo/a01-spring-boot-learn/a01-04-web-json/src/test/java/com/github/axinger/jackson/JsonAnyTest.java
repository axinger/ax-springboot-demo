package com.github.axinger.jackson;

import com.axing.common.json.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.github.axinger.jackson.model.MorePerson;
import com.github.axinger.jackson.model.MorePerson2;
import lombok.Data;
import org.junit.jupiter.api.Test;

import java.util.Map;

public class JsonAnyTest {

    @Data
    public static class StudentExt {
        private String school;
        private Integer grade;
    }


    @Test
    public void jsonAnyTest() {

        MorePerson person = new MorePerson();
        person.setId("1");
        person.setName("张三");

        StudentExt ext = new StudentExt();
        ext.setSchool("南京大学");
        ext.setGrade(3);

        Map<String, Object> map = JsonUtil.DEFAULT.convertValue(ext, new TypeReference<>() {
        });
        System.out.println("map = " + map);

        person.setOtherProperties(map);
        String json = JsonUtil.DEFAULT.toJson(person);
        System.out.println(json);
    }

    /// 不行
    @Test
    public void jsonAnyTest2() {

        MorePerson2<StudentExt> person = new MorePerson2<>();
        person.setId("1");
        person.setName("张三");

        StudentExt ext = new StudentExt();
        ext.setSchool("南京大学");
        ext.setGrade(3);
        person.setExt(ext);


        String json = JsonUtil.DEFAULT.toJson(person);
        System.out.println(json);

        Map<String, Object> map = JsonUtil.DEFAULT.convertValue(person, new TypeReference<>() {
        });
        System.out.println("map = " + map);
    }

}
