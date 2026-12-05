package com.shashi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.session.data.redis.config.ConfigureRedisAction;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

/**
 * Stores the HTTP session in Amazon ElastiCache for Redis (Spring Session). The
 * ElastiCache endpoint is read from ELASTICACHE_ENDPOINT. The session keeps the
 * 30 minute timeout the servlet container used before.
 */
@Configuration
@EnableRedisHttpSession(maxInactiveIntervalInSeconds = 1800)
public class SessionConfig {

	public static final String ELASTICACHE_ENDPOINT_ENV = "ELASTICACHE_ENDPOINT";

	private static final int REDIS_PORT = 6379;

	@Bean
	public RedisConnectionFactory redisConnectionFactory() {
		RedisStandaloneConfiguration redis = new RedisStandaloneConfiguration(
				System.getenv(ELASTICACHE_ENDPOINT_ENV), REDIS_PORT);
		LettuceClientConfiguration client = LettuceClientConfiguration.builder().useSsl().build();
		return new LettuceConnectionFactory(redis, client);
	}

	/** ElastiCache does not allow the CONFIG command Spring Session would run. */
	@Bean
	public static ConfigureRedisAction configureRedisAction() {
		return ConfigureRedisAction.NO_OP;
	}
}
