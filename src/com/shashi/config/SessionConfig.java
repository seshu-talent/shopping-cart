package com.shashi.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.session.data.redis.config.ConfigureRedisAction;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

/**
 * Keeps the HTTP sessions in Amazon ElastiCache for Redis instead of the memory
 * of one server. The servlets keep using HttpSession as before.
 * 
 * ELASTICACHE_ENDPOINT: the Redis endpoint (the sessions stay in the server's
 * memory while it is not set), ELASTICACHE_PORT: its port (default 6379),
 * ELASTICACHE_SSL: "false" turns the in-transit encryption off (default on).
 */
@Configuration
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 1800)
public class SessionConfig {

	private static final int DEFAULT_REDIS_PORT = 6379;
	private static final long REDIS_COMMAND_TIMEOUT_MS = 5000L;

	@Bean
	public LettuceConnectionFactory redisConnectionFactory() {
		String endpoint = System.getenv("ELASTICACHE_ENDPOINT");
		String port = System.getenv("ELASTICACHE_PORT");

		RedisStandaloneConfiguration configuration = new RedisStandaloneConfiguration(endpoint,
				port == null || port.trim().isEmpty() ? DEFAULT_REDIS_PORT : Integer.parseInt(port.trim()));

		LettuceClientConfiguration.LettuceClientConfigurationBuilder client = LettuceClientConfiguration.builder()
				.commandTimeout(Duration.ofMillis(REDIS_COMMAND_TIMEOUT_MS));
		if (!"false".equalsIgnoreCase(System.getenv("ELASTICACHE_SSL"))) {
			client.useSsl();
		}
		return new LettuceConnectionFactory(configuration, client.build());
	}

	/**
	 * ElastiCache does not allow the CONFIG command the session repository would
	 * run at start, and the application must start when Redis cannot be reached.
	 */
	@Bean
	public static ConfigureRedisAction configureRedisAction() {
		return ConfigureRedisAction.NO_OP;
	}
}
