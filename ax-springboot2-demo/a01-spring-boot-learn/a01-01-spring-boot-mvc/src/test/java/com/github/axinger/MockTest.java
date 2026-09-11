//package com.github.axinger;
//
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.InjectMocks;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.boot.test.context.SpringBootTest;
//
//public class MockTest {
//
//    // 不启动 Spring 容器，速度极快
//    @ExtendWith(MockitoExtension.class)
//    class UserServiceTest {
//
//        @Mock // 1. 创建一个 UserRepository 的假对象
//        private UserRepository userRepository;
//
//        @InjectMocks // 2. 创建真实的 UserService，并将上面的假对象注入进去
//        private UserService userService;
//
//        @Test
//        void shouldReturnUserWhenExists() {
//            // Arrange: 定义假对象的行为
//            when(userRepository.findById(1L)).thenReturn(Optional.of(new User("张三")));
//
//            // Act: 执行被测方法
//            User user = userService.getUserById(1L);
//
//            // Assert: 验证结果
//            assertEquals("张三", user.getName());
//            verify(userRepository).findById(1L); // 验证交互
//        }
//    }
//
//    // 启动完整的 Spring 容器，加载所有 Bean
//    @SpringBootTest
//    class UserServiceIntegrationTest {
//
//        @Autowired // 1. 从 Spring 容器中获取真实的 UserService
//        private UserService userService;
//
//        @MockBean // 2. 在 Spring 容器中生成一个假对象，替换掉真实的 UserRepository
//        private UserRepository userRepository;
//
//        @Test
//        void shouldReturnUserWhenExists() {
//            when(userRepository.findById(1L)).thenReturn(Optional.of(new User("张三")));
//
//            User user = userService.getUserById(1L);
//
//            assertEquals("张三", user.getName());
//        }
//    }
//}
