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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import javax.net.ssl.SSLHandshakeException;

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
	void rejectsAClientWithoutCertificate() {
		SSLHandshakeException e = assertThrows(SSLHandshakeException.class, () -> ping(null));

		assertTrue(e.getMessage().contains("certificate_required"), e.getMessage());
	}

	private HttpResponse<String> ping(String keyStore) throws Exception {
		return HttpClient.newBuilder().sslContext(TestKeyStores.sslContext(keyStore, "client-truststore.jks")).build().send(
				HttpRequest.newBuilder(URI.create("https://localhost:" + port + "/ping")).build(),
				HttpResponse.BodyHandlers.ofString());
	}
}
