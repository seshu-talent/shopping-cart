package com.shashi;

import java.nio.file.Paths;
import java.util.EnumSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.DispatcherType;
import javax.servlet.MultipartConfigElement;
import javax.servlet.ServletContainerInitializer;
import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;

import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.startup.Tomcat;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.filter.DelegatingFilterProxy;

import com.shashi.config.SessionConfig;
import com.shashi.srv.AddProductSrv;
import com.shashi.srv.AddtoCart;
import com.shashi.srv.FansMessage;
import com.shashi.srv.LoginSrv;
import com.shashi.srv.LogoutSrv;
import com.shashi.srv.OrderServlet;
import com.shashi.srv.RegisterSrv;
import com.shashi.srv.RemoveProductSrv;
import com.shashi.srv.ShipmentServlet;
import com.shashi.srv.ShowImage;
import com.shashi.srv.UpdateProductSrv;
import com.shashi.srv.UpdateToCart;

/**
 * Starts the shopping cart with an embedded Tomcat, from the executable jar. The
 * servlets keep their @WebServlet addresses, the JSP and static pages are served
 * from the existing WebContent directory, under the old context path and port.
 */
public class EmbeddedServer {

	private static final Logger LOG = Logger.getLogger(EmbeddedServer.class.getName());

	private static final String DEFAULT_PORT = "8080";
	private static final String DEFAULT_CONTEXT_PATH = "/shopping-cart";
	private static final String DEFAULT_WEB_CONTENT_DIR = "WebContent";

	private static final Class<?>[] SERVLETS = { AddProductSrv.class, AddtoCart.class, FansMessage.class,
			LoginSrv.class, LogoutSrv.class, OrderServlet.class, RegisterSrv.class, RemoveProductSrv.class,
			ShipmentServlet.class, ShowImage.class, UpdateProductSrv.class, UpdateToCart.class };

	public static void main(String[] args) throws Exception {
		int port = Integer.parseInt(System.getenv().getOrDefault("PORT", DEFAULT_PORT));
		String contextPath = System.getenv().getOrDefault("CONTEXT_PATH", DEFAULT_CONTEXT_PATH);
		String webContentDir = System.getenv().getOrDefault("WEB_CONTENT_DIR", DEFAULT_WEB_CONTENT_DIR);

		Tomcat tomcat = new Tomcat();
		tomcat.setBaseDir(Paths.get(System.getProperty("java.io.tmpdir"), "tomcat-" + port).toString());
		tomcat.setPort(port);
		tomcat.getConnector();

		Context context = tomcat.addWebapp(contextPath, Paths.get(webContentDir).toAbsolutePath().toString());
		context.setParentClassLoader(EmbeddedServer.class.getClassLoader());

		for (Class<?> servletClass : SERVLETS) {
			String name = servletClass.getSimpleName();
			Wrapper wrapper = Tomcat.addServlet(context, name, (javax.servlet.Servlet) servletClass.newInstance());
			MultipartConfig multipart = servletClass.getAnnotation(MultipartConfig.class);
			if (multipart != null) {
				wrapper.setMultipartConfigElement(new MultipartConfigElement(multipart));
			}
			for (String pattern : servletClass.getAnnotation(WebServlet.class).value()) {
				context.addServletMappingDecoded(pattern, name);
			}
		}

		String elastiCacheEndpoint = System.getenv(SessionConfig.ELASTICACHE_ENDPOINT_ENV);
		if (elastiCacheEndpoint != null && !elastiCacheEndpoint.isEmpty()) {
			context.addServletContainerInitializer(new RedisSessionInitializer(), null);
		}

		tomcat.start();
		tomcat.getServer().await();
	}

	/**
	 * Puts the Spring Session filter in front of every request, so HttpSession is
	 * kept in ElastiCache for Redis. When ElastiCache cannot be set up, the
	 * application still starts, with the container's own sessions as before.
	 */
	private static class RedisSessionInitializer implements ServletContainerInitializer {
		@Override
		public void onStartup(Set<Class<?>> classes, ServletContext servletContext) throws ServletException {
			try {
				final AnnotationConfigWebApplicationContext sessionContext = new AnnotationConfigWebApplicationContext();
				sessionContext.register(SessionConfig.class);
				sessionContext.setServletContext(servletContext);
				sessionContext.refresh();
				servletContext.addFilter("springSessionRepositoryFilter",
						new DelegatingFilterProxy("springSessionRepositoryFilter", sessionContext))
						.addMappingForUrlPatterns(
								EnumSet.of(DispatcherType.REQUEST, DispatcherType.ERROR, DispatcherType.ASYNC), false,
								"/*");
				servletContext.addListener(new ServletContextListener() {
					@Override
					public void contextInitialized(ServletContextEvent event) {
					}

					@Override
					public void contextDestroyed(ServletContextEvent event) {
						sessionContext.close();
					}
				});
			} catch (RuntimeException e) {
				LOG.log(Level.SEVERE, "Redis session store not available, using in-memory sessions", e);
			}
		}
	}
}
