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

import org.apache.camel.support.jsse.KeyManagersParameters;
import org.apache.camel.support.jsse.KeyStoreParameters;
import org.apache.camel.support.jsse.SSLContextParameters;
import org.apache.camel.support.jsse.TrustManagersParameters;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class SSLConfiguration {

	@Bean("clientConfigOneWay")
	@Profile("oneway")
	public SSLContextParameters sslContextParameters(@Value("${keystore-password}") final String password,
			@Value("${truststore-resource}") final String truststore) {
		return getTrustedSSLContextParameters(password, truststore);
	}

	@Bean("clientConfigTwoWays")
	@Profile("twoways")
	public SSLContextParameters sslContextParametersTwoWays(@Value("${keystore-password}") final String password,
			@Value("${truststore-resource}") final String truststore,
			@Value("${keystore-resource}") final String keystore) {
		final SSLContextParameters sslContextParameters = getTrustedSSLContextParameters(password, truststore);

		final KeyStoreParameters ksp = new KeyStoreParameters();
		ksp.setResource(keystore);
		ksp.setPassword(password);

		final KeyManagersParameters kmp = new KeyManagersParameters();
		kmp.setKeyStore(ksp);
		kmp.setKeyPassword(password);

		sslContextParameters.setKeyManagers(kmp);
		sslContextParameters.setCertAlias("client");

		return sslContextParameters;
	}

	private SSLContextParameters getTrustedSSLContextParameters(final String password, final String truststore) {
		final SSLContextParameters sslContextParameters = new SSLContextParameters();

		final KeyStoreParameters ksp = new KeyStoreParameters();
		ksp.setResource(truststore);
		ksp.setPassword(password);

		final TrustManagersParameters tmp = new TrustManagersParameters();
		tmp.setKeyStore(ksp);

		sslContextParameters.setTrustManagers(tmp);

		return sslContextParameters;
	}
}
