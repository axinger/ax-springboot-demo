package com.github.axinger.jackson.view;

import com.fasterxml.jackson.annotation.JsonView;
import com.github.axinger.jackson.view.ApiViews;
import com.github.axinger.jackson.view.ViewUser;
import com.github.axinger.jackson.view.Views;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ViewUserController {

    @JsonView(Views.Public.class)
    @GetMapping("/public/profile")
    public ViewUser getPublicProfile() {
        ViewUser user = new ViewUser();
        user.setUsername("Alice");
        user.setEmail("alice@example.com");
        user.setPasswordHash("123456");
        return user;
    }

    @JsonView(Views.Internal.class)
    @GetMapping("/internal/profile")
    public ViewUser getInternalProfile() {
        ViewUser user = new ViewUser();
        user.setUsername("Alice");
        user.setEmail("alice@example.com");
        user.setPasswordHash("123456");
        return user;
    }

    @JsonView(ApiViews.V1.class)
    public List<ViewUser> getAllUsers() {
        ViewUser user = new ViewUser();
        user.setUsername("Alice");
        user.setEmail("alice@example.com");
        user.setPasswordHash("123456");
        return List.of(user);
    }
}
