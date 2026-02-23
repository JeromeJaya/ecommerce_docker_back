package com.backend.eccomerce_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;
import org.springframework.data.elasticsearch.repository.config.EnableElasticsearchRepositories;

@Configuration
@EnableElasticsearchRepositories(basePackages = "com.backend.eccomerce_backend.repository")
public class ElasticsearchConfig extends ElasticsearchConfiguration {

    @Value("${spring.elasticsearch.uris:http://localhost:9200}")
    private String elasticsearchUri;

    @Override
    public ClientConfiguration clientConfiguration() {
        // Remove http:// or https:// prefix if present for the connectedTo method
        String hostAndPort = elasticsearchUri.replaceAll("^https?://", "");
        return ClientConfiguration.builder()
                .connectedTo(hostAndPort)
                .withBasicAuth("", "") // No auth for local development
                .build();
    }
}
