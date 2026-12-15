package com.api.tca.config.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class VoicerClientConfig {

    @Bean
    public RestClient voicerRestClient(@Value("${tca.voicer.host.url}") String baseUrl,
                                 @Value("${tca.voicer.secret.key}") String secretKey)
    {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(240));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("X-VOICER-KEY", secretKey)
                .build();
    }

    @Bean
    public WebClient voicerWebClient(
            @Value("${tca.voicer.host.url}") String baseUrl,
            @Value("${tca.voicer.secret.key}") String secretKey
    ) {
        return WebClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-VOICER-KEY", secretKey)
                .build();
    }
}
