/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.ai.vertexai.embedding;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.util.Base64;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.aiplatform.v1.PredictionServiceSettings;
import com.google.cloud.aiplatform.v1.stub.PredictionServiceStubSettings;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link VertexAiEmbeddingConnectionDetails}.
 */
class VertexAiEmbeddingConnectionDetailsTests {

	@Test
	void credentialsAreUsedWithDefaultServiceScopes() throws Exception {
		PredictionServiceSettings settings = VertexAiEmbeddingConnectionDetails.builder()
			.projectId("test-project")
			.credentials(serviceAccountCredentials())
			.build()
			.getPredictionServiceSettings();

		ServiceAccountCredentials credentials = getCredentials(settings);
		assertThat(credentials.getClientEmail()).isEqualTo("test@example.com");
		assertThat(credentials.getScopes())
			.containsExactlyInAnyOrderElementsOf(PredictionServiceStubSettings.getDefaultServiceScopes());
		assertThat(settings.getEndpoint()).isEqualTo(VertexAiEmbeddingConnectionDetails.DEFAULT_ENDPOINT);
	}

	@Test
	void existingCredentialsScopesAreKept() throws Exception {
		PredictionServiceSettings settings = VertexAiEmbeddingConnectionDetails.builder()
			.projectId("test-project")
			.credentials(serviceAccountCredentials().createScoped("custom-scope"))
			.build()
			.getPredictionServiceSettings();

		assertThat(getCredentials(settings).getScopes()).containsExactly("custom-scope");
	}

	@Test
	void serviceAccountCredentialsAuthenticateWithoutTokenServer() throws Exception {
		assertThat(selfSignedJwtClaims(serviceAccountCredentials())).contains("\"iss\":\"test@example.com\"")
			.contains(
					"\"scope\":\"" + String.join(" ", PredictionServiceStubSettings.getDefaultServiceScopes()) + "\"");
		assertThat(selfSignedJwtClaims(serviceAccountCredentials().createScoped("custom-scope")))
			.contains("\"scope\":\"custom-scope\"");
	}

	@Test
	void predictionServiceSettingsTakePrecedenceOverCredentials() throws Exception {
		PredictionServiceSettings customSettings = PredictionServiceSettings.newBuilder()
			.setEndpoint("custom.example.com:443")
			.build();

		VertexAiEmbeddingConnectionDetails connectionDetails = VertexAiEmbeddingConnectionDetails.builder()
			.projectId("test-project")
			.location("europe-west1")
			.credentials(serviceAccountCredentials())
			.predictionServiceSettings(customSettings)
			.build();

		assertThat(connectionDetails.getPredictionServiceSettings()).isSameAs(customSettings);
	}

	private static String selfSignedJwtClaims(GoogleCredentials credentials) throws IOException {
		PredictionServiceSettings settings = VertexAiEmbeddingConnectionDetails.builder()
			.projectId("test-project")
			.credentials(credentials)
			.build()
			.getPredictionServiceSettings();

		String authorization = getCredentials(settings).getRequestMetadata().get("Authorization").get(0);
		String[] jwt = authorization.substring("Bearer ".length()).split("\\.");
		return new String(Base64.getUrlDecoder().decode(jwt[1]), StandardCharsets.UTF_8);
	}

	private static ServiceAccountCredentials getCredentials(PredictionServiceSettings settings) throws IOException {
		return (ServiceAccountCredentials) settings.getCredentialsProvider().getCredentials();
	}

	private static ServiceAccountCredentials serviceAccountCredentials() throws Exception {
		return ServiceAccountCredentials.newBuilder()
			.setClientEmail("test@example.com")
			.setPrivateKey(KeyPairGenerator.getInstance("RSA").generateKeyPair().getPrivate())
			.setHttpTransportFactory(() -> {
				throw new IllegalStateException("The token server must not be called");
			})
			.build();
	}

}
