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
          .route("miembros-service", r -> r.path("/miembros/**")
              .uri("lb://miembros-service"))
          .route("equipos-service", r -> r.path("/equipos/**")
              .uri("lb://equipos-service"))
          .route("entrenadores-service", r -> r.path("/entrenadores/**")
              .uri("lb://entrenadores-service"))
          .route("clases-service", r -> r.path("/clases/**")
              .uri("lb://clases-service"))
          .build();
  }

  @Bean
  @LoadBalanced
  public WebClient.Builder loadBalancedWebClientBuilder() {
      return WebClient.builder();
  }

}