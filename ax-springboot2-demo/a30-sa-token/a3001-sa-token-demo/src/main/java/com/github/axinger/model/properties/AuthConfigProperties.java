package com.github.axinger.model.properties;

import com.github.axinger.model.entity.PathEntity;
import com.github.axinger.model.entity.UserInfoEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@Data
@AllArgsConstructor
@ConfigurationProperties(prefix = "auth-config")
public class AuthConfigProperties {

    private List<PathEntity> apiPathList;
    private List<String> ignorePathList;
    private List<String> matchPathList;
    private List<String> notMatchPathList;
    private List<UserInfoEntity> userList;

}
