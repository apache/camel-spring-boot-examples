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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

/**
 * The key stores that generate-certificates.sh creates, generated in a temporary directory.
 */
final class TestKeyStores {

	static final String PASSWORD = "pass123";

	private static final Path DIR = generate();

	private TestKeyStores() {
	}

	static String resource(String name) {
		return "file:" + DIR.resolve(name);
	}

	/** The SSLContext of the other side: with its own key store, or null to send no certificate. */
	static SSLContext sslContext(String keyStore, String trustStore) throws Exception {
		KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
		kmf.init(keyStore != null ? load(keyStore) : null, PASSWORD.toCharArray());
		TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
		tmf.init(load(trustStore));
		SSLContext context = SSLContext.getInstance("TLS");
		context.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);
		return context;
	}

	private static KeyStore load(String name) throws Exception {
		return KeyStore.getInstance(DIR.resolve(name).toFile(), PASSWORD.toCharArray());
	}

	private static Path generate() {
		try {
			Path dir = Files.createTempDirectory(Path.of("target"), "keystores").toAbsolutePath();
			for (String alias : List.of("server", "client")) {
				keytool(dir, alias + ".jks", "-genkeypair", "-alias", alias, "-dname", "cn=localhost", "-keyalg", "RSA");
				keytool(dir, alias + ".jks", "-exportcert", "-alias", alias, "-file", dir.resolve(alias + ".cer").toString());
			}
			keytool(dir, "client-truststore.jks", "-importcert", "-noprompt", "-alias", "server", "-file", dir.resolve("server.cer").toString());
			keytool(dir, "server-truststore.jks", "-importcert", "-noprompt", "-alias", "client", "-file", dir.resolve("client.cer").toString());
			return dir;
		} catch (Exception e) {
			throw new IllegalStateException("Cannot generate the key stores", e);
		}
	}

	private static void keytool(Path dir, String keyStore, String... args) throws IOException, InterruptedException {
		List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool").toString()));
		command.addAll(List.of(args));
		command.addAll(List.of("-keystore", dir.resolve(keyStore).toString(), "-storepass", PASSWORD));
		Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
		String output = new String(process.getInputStream().readAllBytes());
		if (process.waitFor() != 0) {
			throw new IOException("keytool failed: " + output);
		}
	}
}
