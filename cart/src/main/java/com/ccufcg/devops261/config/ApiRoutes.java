package com.ccufcg.devops261.config;

import lombok.Getter;

@Getter
public enum ApiRoutes {
    // Bases - Usando o nome do serviço no Docker (products-api) em vez de localhost
    PRODUCT_SERVICE(System.getenv("PRODUCT_SERVICE_URL") != null ? System.getenv("PRODUCT_SERVICE_URL") : "http://products-api:8001/products"),
    CART_BASE("/cart"),
    
    // Endpoints Compostos (Externos)
    PRODUCT_BY_ID(null, "/%d") {
        @Override
        public String getRoute() {
            return PRODUCT_SERVICE.getRoute() + "/%d";
        }
    },
    
    // Endpoints Compostos (Internos)
    CART_BY_USER(CART_BASE, "/{userId}"),
    CART_BY_PRODUCT(CART_BASE, "/{userId}/{productId}"),
    
    HEALTH("/health");

    private final String route;

    ApiRoutes(String route) {
        this.route = route;
    }

    ApiRoutes(ApiRoutes base, String path) {
        this.route = (base != null ? base.getRoute() : "") + path;
    }

    public String getFormatted(Object... args) {
        return String.format(getRoute(), args);
    }
    
    public String getRoute() {
        return route;
    }
}
