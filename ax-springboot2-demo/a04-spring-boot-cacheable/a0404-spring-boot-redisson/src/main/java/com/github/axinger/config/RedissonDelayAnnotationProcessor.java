package com.github.axinger.config;

import com.github.axinger.annotation.RedissonDelayListener;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBlockingQueue;
import org.redisson.api.RDelayedQueue;
import org.redisson.api.RedissonClient;
import org.springframework.aop.framework.AopProxyUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.ReflectionUtils;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Redisson 延迟消息注解处理器
 *
 * <pre>
 * 启动流程:
 *   1. Spring 创建 Bean
 *   2. postProcessAfterInitialization 扫描 @RedissonDelayListener 方法
 *   3. 为每个方法创建 RBlockingQueue + RDelayedQueue + 守护线程
 *   4. 守护线程阻塞 take(), 消息到达时反射调用方法
 *   5. @PreDestroy 关闭所有消费者线程
 * </pre>
 */
@Slf4j
@Configuration
public class RedissonDelayAnnotationProcessor implements BeanPostProcessor {

    @Resource
    private RedissonClient redissonClient;

    private final List<Consumer> consumers = new ArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean(true);

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        Class<?> targetClass = AopProxyUtils.ultimateTargetClass(bean);

        ReflectionUtils.doWithMethods(targetClass, method -> {
            RedissonDelayListener ann = AnnotationUtils.findAnnotation(method, RedissonDelayListener.class);
            if (ann != null) {
                register(bean, method, ann);
            }
        });

        return bean;
    }

    private void register(Object bean, Method method, RedissonDelayListener ann) {
        String queueName = ann.value();
        int concurrency = ann.concurrency();

        // 推断消息类型
        Class<?> msgType = inferMessageType(method);

        @SuppressWarnings("unchecked")
        RBlockingQueue<Object> blockingQueue = (RBlockingQueue<Object>) redissonClient.getBlockingQueue(queueName);
        RDelayedQueue<Object> delayedQueue = redissonClient.getDelayedQueue(blockingQueue);

        for (int i = 0; i < concurrency; i++) {
            int idx = i;
            Thread t = new Thread(() -> {
                log.info("[延迟监听] 启动: queue={}, thread={}, handler={}.{}",
                        queueName, idx, bean.getClass().getSimpleName(), method.getName());

                while (running.get() && !Thread.currentThread().isInterrupted()) {
                    try {
                        Object msg = blockingQueue.take();
                        ReflectionUtils.invokeMethod(method, bean, msg);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception e) {
                        log.error("[延迟监听] 消费异常: queue={}", queueName, e);
                    }
                }

                log.info("[延迟监听] 结束: queue={}, thread={}", queueName, idx);
            }, "delay-listener-" + queueName + "-" + idx);
            t.setDaemon(true);
            t.start();
        }

        consumers.add(new Consumer(queueName, delayedQueue, blockingQueue));
        log.info("[延迟监听] 注册: queue={}, method={}.{}, concurrency={}",
                queueName, bean.getClass().getSimpleName(), method.getName(), concurrency);
    }

    /** 推断方法的第一个参数类型作为消息类型 */
    private Class<?> inferMessageType(Method method) {
        Type[] types = method.getGenericParameterTypes();
        if (types.length > 0 && types[0] instanceof ParameterizedType) {
            return (Class<?>) ((ParameterizedType) types[0]).getRawType();
        }
        return method.getParameterTypes().length > 0 ? method.getParameterTypes()[0] : Object.class;
    }

    @PreDestroy
    public void destroy() {
        running.set(false);
        int count = consumers.size();
        consumers.forEach(c -> {
            c.delayedQueue.destroy();
            log.debug("[延迟监听] 已销毁: queue={}", c.name);
        });
        consumers.clear();
        log.info("[延迟监听] 已关闭, 共释放 {} 个消费者", count);
    }

    /** 消费者信息 */
    private record Consumer(String name, RDelayedQueue<Object> delayedQueue, RBlockingQueue<Object> blockingQueue) {}
}
