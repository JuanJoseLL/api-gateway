package com.gateway.api.config;

import com.gateway.api.AggregationFilter;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GatewayConfig {

    @Bean
    public GlobalFilter customGlobalFilter() {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authHeader != null) {
                return chain.filter(exchange.mutate()
                        .request(request.mutate()
                                .header(HttpHeaders.AUTHORIZATION, authHeader)
                                .build())
                        .build());
            }
            return chain.filter(exchange);
        };
    }

  @Bean
  public RouteLocator customRouteLocator(RouteLocatorBuilder builder, AggregationFilter aggregationFilter) {
      return builder.routes()
          .route("aggregated-info", r -> r.path("/aggregated-info")
              .filters(f -> f.filter(aggregationFilter))
              .uri("no://op"))
          .route("circulacion-service", r -> r.path("/circulacion/**")
              .uri("lb://circulacion-service"))
          .route("catalogo-service", r -> r.path("/catalogo/**")
              .uri("lb://catalogo-service"))
          .route("usuario-service", r -> r.path("/usuarios/**")
              .uri("lb://usuario-service"))
          .route("notificacion-service", r -> r.path("/notificaciones/**")
              .uri("lb://notificacion-service"))
          .build();
  }

  @Bean
  @LoadBalanced
  public WebClient.Builder loadBalancedWebClientBuilder() {
      return WebClient.builder();
  }

}