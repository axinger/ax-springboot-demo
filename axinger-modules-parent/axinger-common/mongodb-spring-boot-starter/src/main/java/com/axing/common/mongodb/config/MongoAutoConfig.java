package com.axing.common.mongodb.config;

import com.axing.common.mongodb.service.MongoService;
import com.axing.common.mongodb.service.impl.MongoDBServiceImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnSingleCandidate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.convert.DbRefResolver;
import org.springframework.data.mongodb.core.convert.DefaultDbRefResolver;
import org.springframework.data.mongodb.core.convert.DefaultMongoTypeMapper;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

/**
 * @author xing
 * @version 1.0.0
 * @ClassName MongoConfig.java
 * @description 去除数据库中_clas字段
 * @createTime 2022年05月06日 22:31:00
 */

@Configuration
public class MongoAutoConfig {

    /**
     * 覆盖默认的 MongoTemplate，注入自定义的 MappingMongoConverter，
     * 从而确保 DefaultMongoTypeMapper(null) 生效，去除 _class 字段。
     */
    @Bean
    @ConditionalOnSingleCandidate(MongoDatabaseFactory.class)
    public MongoTemplate mongoTemplate(MongoDatabaseFactory factory,
                                       MongoMappingContext context) {
        DbRefResolver dbRefResolver = new DefaultDbRefResolver(factory);
        MappingMongoConverter converter = new MappingMongoConverter(dbRefResolver, context);
        converter.setTypeMapper(new DefaultMongoTypeMapper(null));
        return new MongoTemplate(factory, converter);
    }

    @Bean
    @ConditionalOnMissingBean(MongoService.class)
    public MongoService mongoService(MongoTemplate mongoTemplate) {
        return new MongoDBServiceImpl(mongoTemplate);
    }
}
