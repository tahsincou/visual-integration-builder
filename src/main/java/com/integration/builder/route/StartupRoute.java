package com.integration.builder.route;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class StartupRoute extends RouteBuilder {

	@Override
	public void configure() {

		from("timer:integration-builder?period=20000")

				.routeId("integration-builder-startup-route")

				.setBody(constant("Visual Integration Builder Camel route is running"))

				.log("${body}");
	}
}