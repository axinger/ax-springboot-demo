package com.github.axinger.jackson.view;

import com.fasterxml.jackson.annotation.JsonView;
import com.github.axinger.jackson.view.Views;

import java.math.BigDecimal;

public class Order {
    @JsonView(Views.Public.class)
    private String orderId;

    @JsonView(Views.Internal.class)
    private ViewUser customer;  // 会使用ViewUser类上的视图配置

    @JsonView(Views.Admin.class)
    private BigDecimal discount;
}
