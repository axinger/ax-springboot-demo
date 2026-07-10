package com.github.axinger.io;

import lombok.Cleanup;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.io.Console;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Scanner;

/**
 * IO 合并测试。
 * 合并来源：FileTests / CloseTests / 输入输出Test（main 方法拆分为 @Test 方法）
 */
public class IoTests {

    // ===== FileTests 部分 =====

    @Test
    @Order(1)
    @DisplayName("File 获取名称/路径/绝对路径/父目录（FileTests#test）")
    void filePaths() {
        File file = new File("a/b/c/124.png");
        System.out.println("file.getName() = " + file.getName());

        System.out.println("file.getPath() = " + file.getPath());
        System.out.println("file.getAbsolutePath() = " + file.getAbsolutePath());

        System.out.println("file.getParent() = " + file.getParent());
    }

    // ===== CloseTests 部分 =====

    @Test
    @Order(2)
    @DisplayName("try-with-resources 自动关闭多个资源（CloseTests#test01）")
    void tryWithResourcesAutoClose() {
        // 语法糖，不用主动关闭流
        try (MyClose1 myClose1 = new MyClose1();
             MyClose2 myClose2 = new MyClose2();
        ) {
            System.out.println("myClose1 = " + myClose1);
            System.out.println("myClose2 = " + myClose2);

        } catch (Exception e) {
            System.out.println("e = " + e);
        }
    }

    @Test
    @Order(3)
    @DisplayName("lombok @Cleanup 注解关闭资源（CloseTests#test02）")
    void lombokCleanupClose() {
        // lombok注解
        try {

            @Cleanup MyClose1 myClose1 = new MyClose1();
            @Cleanup MyClose2 myClose2 = new MyClose2();
            System.out.println("myClose1 = " + myClose1);
            System.out.println("myClose2 = " + myClose2);

        } catch (Exception e) {
            System.out.println("e = " + e);
        } finally {
            System.out.println("finally===============");
        }
    }

    // ===== 输入输出Test 部分（原 main 方法拆分为 @Test 方法）=====

    @Test
    @Order(4)
    @DisplayName("Scanner 从输入读取字符串与整数（输入输出#SystemInExample）")
    void scannerReadInput() {
        // 模拟 Scanner(System.in)，使用字符串作为输入源
        String input = "张三\n25\n";
        Scanner scanner = new Scanner(input); // 将输入源包装为 Scanner

        System.out.print("请输入您的姓名: ");
        String name = scanner.nextLine(); // 读取一行字符串
        System.out.println("您好，" + name);

        System.out.print("请输入您的年龄: ");
        int age = scanner.nextInt(); // 读取整数
        System.out.println("您的年龄是: " + age);

        scanner.close();
    }

    @Test
    @Order(5)
    @DisplayName("Console 读取输入与密码（输入输出#ConsoleExample，使用模拟实现）")
    void consoleReadInputAndPassword() {
        // System.console() 在 IDE 中通常返回 null，此处用模拟演示控制台读写逻辑
        // 原实现通过 System.console() 直接读取；这里用 Scanner 模拟同样的控制台山
        Console console = System.console();
        if (console == null) {
            System.out.println("无法获取控制台对象，可能在 IDE 中运行。");
            // 使用模拟输入继续演示
            simulateConsoleDemo();
            return;
        }

        String name = console.readLine("请输入您的姓名: ");
        console.printf("您好，%s！\n", name);

        char[] password = console.readPassword("请输入密码: ");
        console.printf("您输入的密码长度是：%d\n", password.length);
    }

    private void simulateConsoleDemo() {
        // 使用 PrintWriter 模拟 console.printf 输出
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);

        Scanner scanner = new Scanner("张三\n123456\n");

        pw.print("请输入您的姓名: ");
        pw.flush();
        String name = scanner.nextLine(); // 读取一行字符串
        pw.printf("您好，%s！\n", name);

        pw.print("请输入密码: ");
        pw.flush();
        String password = scanner.nextLine(); // 模拟隐藏的密码读取
        pw.printf("您输入的密码长度是：%d\n", password.length());

        pw.flush();
        System.out.println(sw);

        scanner.close();
    }
}
