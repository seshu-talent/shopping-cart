package com.shashi;

import java.io.File;
import java.net.URISyntaxException;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.JarResourceSet;
import org.apache.catalina.webresources.StandardRoot;

/**
 * Starts the shopping cart on an embedded Tomcat: the servlets, filters and
 * JSPs are the ones the WAR held, served from the same web content folder at
 * the same URLs.
 * 
 * PORT: listen port (default 8080), CONTEXT_PATH: context path (default
 * /shopping-cart), WEB_CONTENT_DIR: the web content folder (default
 * WebContent).
 */
public class Main {

	private static final int DEFAULT_PORT = 8080;
	private static final String DEFAULT_CONTEXT_PATH = "/shopping-cart";
	private static final String DEFAULT_WEB_CONTENT_DIR = "WebContent";

	public static void main(String[] args) throws LifecycleException, URISyntaxException {
		int port = Integer.parseInt(getenv("PORT", String.valueOf(DEFAULT_PORT)));
		String contextPath = getenv("CONTEXT_PATH", DEFAULT_CONTEXT_PATH);
		String webContentDir = getenv("WEB_CONTENT_DIR", DEFAULT_WEB_CONTENT_DIR);

		Tomcat tomcat = new Tomcat();
		tomcat.setBaseDir(System.getProperty("java.io.tmpdir"));
		tomcat.setPort(port);
		tomcat.getConnector();

		Context context = tomcat.addWebapp(contextPath, new File(webContentDir).getAbsolutePath());

		// the compiled servlets of this application are the classes of the web application
		File code = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI());
		WebResourceRoot resources = new StandardRoot(context);
		if (code.isDirectory()) {
			resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes", code.getAbsolutePath(), "/"));
		} else {
			resources.addPreResources(new JarResourceSet(resources, "/WEB-INF/classes/com/shashi",
					code.getAbsolutePath(), "/com/shashi"));
		}
		context.setResources(resources);

		tomcat.start();
		tomcat.getServer().await();
	}

	private static String getenv(String name, String defaultValue) {
		String value = System.getenv(name);
		return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
	}
}
