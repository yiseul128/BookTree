package com.booktree.config;

import java.io.IOException;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the React app bundled in {@code classpath:/static/}.
 *
 * <p>React handles page navigation in the browser, so a path such as {@code /books/42} is not a
 * file on the server. Any request that isn't an API call and doesn't look like a file gets
 * {@code index.html}, and React shows the right page from there.
 */
@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

	private static final String STATIC_LOCATION = "classpath:/static/";

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/**")
				.addResourceLocations(STATIC_LOCATION)
				.resourceChain(true)
				.addResolver(new SpaFallbackResourceResolver());
	}

	static class SpaFallbackResourceResolver extends PathResourceResolver {

		private static final Resource INDEX = new ClassPathResource("static/index.html");

		@Override
		protected Resource getResource(String resourcePath, Resource location) throws IOException {
			Resource requested = location.createRelative(resourcePath);
			if (requested.exists() && requested.isReadable()) {
				return requested;
			}
			if (isApiPath(resourcePath) || looksLikeFile(resourcePath)) {
				return null; // a real 404
			}
			return INDEX.exists() ? INDEX : null;
		}

		private static boolean isApiPath(String path) {
			return path.startsWith("api/") || path.equals("api") || path.startsWith("actuator/");
		}

		private static boolean looksLikeFile(String path) {
			int lastSlash = path.lastIndexOf('/');
			return path.indexOf('.', lastSlash + 1) >= 0;
		}

	}

}
