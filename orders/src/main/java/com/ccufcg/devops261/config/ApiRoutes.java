package com.ccufcg.devops261.config;

import lombok.Getter;

@Getter
public enum ApiRoutes {

    PRODUCT_SERVICE(
            System.getenv("PRODUCT_SERVICE_URL") != null
                    ? System.getenv("PRODUCT_SERVICE_URL")
                    : "http://localhost:8001/products"
    ),

    CART_SERVICE(
            System.getenv("CART_SERVICE_URL") != null
                    ? System.getenv("CART_SERVICE_URL")
                    : "http://localhost:8002/cart"
    ),

    PRODUCT_BY_ID(PRODUCT_SERVICE, "/%d"),

    CART_BY_USER(CART_SERVICE, "/%d");

    private final String route;

    ApiRoutes(String route) {
        this.route = route;
    }

    ApiRoutes(ApiRoutes base, String path) {
        this.route = base.getRoute() + path;
    }

    public String getFormatted(Object... args) {
        return String.format(route, args);
    }

    public String getRoute() {
        return route;
    }
}