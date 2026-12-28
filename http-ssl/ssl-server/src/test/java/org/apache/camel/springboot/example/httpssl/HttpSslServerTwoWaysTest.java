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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;

import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@CamelSpringBootTest
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("twoways")
@DirtiesContext
class HttpSslServerTwoWaysTest {

	@LocalServerPort
	private int port;

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		registry.add("spring.ssl.bundle.jks.server.keystore.location", () -> TestKeyStores.resource("server.jks"));
		registry.add("spring.ssl.bundle.jks.server.keystore.password", () -> TestKeyStores.PASSWORD);
		registry.add("spring.ssl.bundle.jks.server.truststore.location", () -> TestKeyStores.resource("server-truststore.jks"));
		registry.add("spring.ssl.bundle.jks.server.truststore.password", () -> TestKeyStores.PASSWORD);
	}

	@Test
	void acceptsAClientWithCertificate() throws Exception {
		HttpResponse<String> response = ping("client.jks");

		assertEquals(200, response.statusCode());
		assertEquals("pong", response.body());
	}

	@Test
	void rejectsAClientWithoutCertificate() throws Exception {
		// the server is up, so the certificate is the only difference with the call that fails
		assertEquals(200, ping("client.jks").statusCode());

		// a TLS alert or, when the server closes the connection first, a connection reset
		IOException e = assertThrows(IOException.class, () -> ping(null));
		assertFalse(e instanceof HttpTimeoutException, "The server must reject the client, not hang");
	}

	private HttpResponse<String> ping(String keyStore) throws Exception {
		return HttpClient.newBuilder().sslContext(TestKeyStores.sslContext(keyStore, "client-truststore.jks")).build().send(
				HttpRequest.newBuilder(URI.create("https://localhost:" + port + "/ping")).timeout(Duration.ofSeconds(30)).build(),
				HttpResponse.BodyHandlers.ofString());
	}
}
