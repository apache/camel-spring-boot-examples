/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.camel.springboot.example.httpssl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import javax.net.ssl.SSLParameters;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Calls the client, which calls an HTTPS server that does not ask for a client certificate.
 */
@CamelSpringBootTest
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("oneway")
@DirtiesContext
class HttpSslClientOneWayTest {

	// only the HTTPS server knows it, so a response with it proves that the client called the server
	private static final String PONG = "pong-" + UUID.randomUUID();

	private static HttpsServer server;

	@LocalServerPort
	private int port;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) throws Exception {
		server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		server.setHttpsConfigurator(new HttpsConfigurator(TestKeyStores.sslContext("server.jks", "server-truststore.jks")) {
			@Override
			public void configure(HttpsParameters params) {
				SSLParameters ssl = getSSLContext().getDefaultSSLParameters();
				ssl.setNeedClientAuth(false);
				params.setSSLParameters(ssl);
			}
		});
		server.createContext("/", exchange -> {
			// the context matches every path, so check that the client calls exactly /ping
			boolean found = "/ping".equals(exchange.getRequestURI().getPath());
			byte[] body = (found ? PONG : "not found").getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(found ? 200 : 404, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();

		registry.add("ssl-server.url", () -> "https://localhost:" + server.getAddress().getPort());
		registry.add("keystore-password", () -> TestKeyStores.PASSWORD);
		// one way: the client needs no key store of its own
		registry.add("keystore-resource", () -> TestKeyStores.resource("does-not-exist.jks"));
		registry.add("truststore-resource", () -> TestKeyStores.resource("client-truststore.jks"));
	}

	@AfterAll
	static void stopServer() {
		server.stop(0);
	}

	@Test
	void callsTheServer() throws Exception {
		HttpResponse<String> response = HttpClient.newHttpClient().send(
				HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/ping")).timeout(Duration.ofSeconds(30)).build(),
				HttpResponse.BodyHandlers.ofString());

		assertEquals(200, response.statusCode());
		assertEquals(PONG, response.body());
	}
}
