package com.shashi.config;

import javax.servlet.ServletContext;

import org.springframework.session.web.context.AbstractHttpSessionApplicationInitializer;

/**
 * Registers the Spring Session filter in front of every servlet, so that
 * HttpSession is stored in Redis. Without ELASTICACHE_ENDPOINT nothing is
 * registered and the container keeps the sessions, as before.
 */
public class SessionInitializer extends AbstractHttpSessionApplicationInitializer {

	public SessionInitializer() {
		super(SessionConfig.class);
	}

	@Override
	public void onStartup(ServletContext servletContext) {
		String endpoint = System.getenv("ELASTICACHE_ENDPOINT");
		if (endpoint == null || endpoint.trim().isEmpty()) {
			return;
		}
		super.onStartup(servletContext);
	}
}
