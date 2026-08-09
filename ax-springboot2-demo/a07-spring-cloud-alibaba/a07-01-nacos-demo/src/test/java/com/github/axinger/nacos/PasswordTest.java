package com.github.axinger.nacos;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordTest {

    @Test
    void contextLoads() {

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        String nacos = encoder.encode("nacos");
        System.out.println("nacos = " + nacos);

        boolean nacos1 = encoder.matches("nacos", "$2a$10$a7jexAdn/ZqhaUDrbS.NzuD4NyYc0IGGGqiKGv/zEMI3UwGPLDPxm");
        System.out.println("nacos1 = " + nacos1);

        boolean nacos2 = encoder.matches("NACOS", "$2a$10$a7jexAdn/ZqhaUDrbS.NzuD4NyYc0IGGGqiKGv/zEMI3UwGPLDPxm");
        System.out.println("nacos2 = " + nacos2);
        
        //$2a$10$Cm8Oqbnr1Sxg2KDYzr5mpeSqIJ7INn1WcdGQUZ25lyS6xbC1cdPYK
//        //$2a$10$.4HmcXMi3ANlZqAKNsfomeu4ITxbtnz9Jq3thOfNVQQc.lS.7iCGu
//        System.out.println("nacos = " + nacos);
//
//        String nacos2 = new BCryptPasswordEncoder().encode("NACOS");
//        //$2a$10$o/uPbw1TfGQLqOUwZOCOq.ZLaGHEbHpqHeiEE9rWhEC85mmpkcRSu
//        System.out.println("nacos2 = " + nacos2);

    }
}
