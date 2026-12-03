package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.http.ApiHttpClient;
import org.example.mapper.BookMapper;
import org.example.mapper.CharacterMapper;
import org.example.mapper.WeatherMapper;
import org.example.registry.SourceRegistry;
import org.example.source.BookSource;
import org.example.source.CharacterSource;
import org.example.source.DataSource;
import org.example.source.WeatherSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;
import java.util.List;

@Configuration
public class SpringConfig {
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    @Bean(destroyMethod = "close")
    public HttpClient httpClient() {
        return HttpClient.newHttpClient();
    }

    @Bean
    public ApiHttpClient apiHttpClient(HttpClient httpClient) {
        return new ApiHttpClient(httpClient);
    }

    @Bean
    public WeatherMapper weatherMapper(ObjectMapper objectMapper) {
        return new WeatherMapper(objectMapper);
    }

    @Bean
    public BookMapper bookMapper(ObjectMapper objectMapper) {
        return new BookMapper(objectMapper);
    }

    @Bean
    public CharacterMapper characterMapper(ObjectMapper objectMapper) {
        return new CharacterMapper(objectMapper);
    }

    @Bean
    public WeatherSource weatherSource(
            ApiHttpClient apiClient,
            WeatherMapper weatherMapper) {
        return new WeatherSource(apiClient, weatherMapper);
    }

    @Bean
    public BookSource bookSource(
            ApiHttpClient apiClient,
            BookMapper bookMapper) {
        return new BookSource(apiClient, bookMapper);
    }

    @Bean
    public CharacterSource characterSource(
            ApiHttpClient apiClient,
            CharacterMapper characterMapper) {
        return new CharacterSource(apiClient, characterMapper);
    }

    @Bean
    public  SourceRegistry sourceRegistry(List<DataSource> sources) {
        return new SourceRegistry(sources);
    }
}
