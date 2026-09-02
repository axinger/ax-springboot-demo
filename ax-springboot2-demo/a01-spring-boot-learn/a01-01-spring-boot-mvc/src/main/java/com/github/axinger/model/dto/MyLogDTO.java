package com.github.axinger.model.dto;

import lombok.Data;

/**
 * MyLogDTO - 演示接口 vs 继承的使用
 * <p>
 * 继承一个类 + 实现多个接口 = 最佳实践
 */
@Data
public class MyLogDTO implements BaseDTO {

    private String id;
    private String action;
    private String ipAddress;


    public static void main(String[] args) {


        MyLogDTO myLogDTO = new MyLogDTO();

        myLogDTO.setId("1,2,3");

        test(myLogDTO);

        System.out.println("myLogDTO.getName() = " + myLogDTO.getName());
    }

    public static void test(BaseDTO dto) {
        System.out.println("test getId==== " + dto.getId());
        System.out.println("test getName==== " + dto.getName());
    }

}
