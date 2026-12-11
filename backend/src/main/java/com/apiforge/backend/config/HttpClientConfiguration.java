package com.apiforge.backend.config;

import com.apiforge.backend.service.DestinationPolicy;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.UnknownHostException;
import java.util.concurrent.TimeUnit;

@Configuration
public class HttpClientConfiguration {

    @Bean(destroyMethod = "close")
    CloseableHttpClient outboundHttpClient(
            DestinationPolicy destinationPolicy,
            @Value("${apiforge.execution.connect-timeout-ms:5000}") int connectTimeoutMs,
            @Value("${apiforge.execution.response-timeout-ms:15000}") int responseTimeoutMs) {
        DnsResolver safeDnsResolver = new DnsResolver() {
            @Override
            public java.net.InetAddress[] resolve(String host) throws UnknownHostException {
                return destinationPolicy.resolvePublic(host);
            }

            @Override
            public String resolveCanonicalHostname(String host) throws UnknownHostException {
                resolve(host);
                return host;
            }
        };

        var connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
                .setDnsResolver(safeDnsResolver)
                .setDefaultConnectionConfig(ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.of(connectTimeoutMs, TimeUnit.MILLISECONDS))
                        .build())
                .setMaxConnTotal(100)
                .setMaxConnPerRoute(20)
                .build();
        var requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.of(connectTimeoutMs, TimeUnit.MILLISECONDS))
                .setResponseTimeout(Timeout.of(responseTimeoutMs, TimeUnit.MILLISECONDS))
                .build();

        return HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .disableRedirectHandling()
                .disableAutomaticRetries()
                .disableCookieManagement()
                .disableContentCompression()
                .build();
    }
}
