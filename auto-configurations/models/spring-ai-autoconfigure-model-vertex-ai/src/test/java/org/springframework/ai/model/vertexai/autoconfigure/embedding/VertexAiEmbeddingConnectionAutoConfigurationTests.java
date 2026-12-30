/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.ai.model.vertexai.autoconfigure.embedding;

import java.io.FileNotFoundException;

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.UserCredentials;
import com.google.cloud.aiplatform.v1.PredictionServiceSettings;
import org.junit.jupiter.api.Test;

import org.springframework.ai.vertexai.embedding.VertexAiEmbeddingConnectionDetails;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link VertexAiEmbeddingConnectionAutoConfiguration}.
 */
class VertexAiEmbeddingConnectionAutoConfigurationTests {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
		.withConfiguration(AutoConfigurations.of(VertexAiEmbeddingConnectionAutoConfiguration.class))
		.withPropertyValues("spring.ai.vertex.ai.embedding.project-id=test-project",
				"spring.ai.vertex.ai.embedding.location=europe-west1");

	@Test
	void credentialsUriIsUsed() {
		this.contextRunner
			.withPropertyValues("spring.ai.vertex.ai.embedding.credentials-uri=classpath:fake-credentials.json")
			.run(context -> {
				PredictionServiceSettings settings = context.getBean(VertexAiEmbeddingConnectionDetails.class)
					.getPredictionServiceSettings();
				assertThat(settings.getCredentialsProvider()).isInstanceOf(FixedCredentialsProvider.class);
				assertThat(settings.getCredentialsProvider().getCredentials())
					.isInstanceOfSatisfying(UserCredentials.class, credentials -> assertThat(credentials.getClientId())
						.isEqualTo("test-client-id.apps.googleusercontent.com"));
				assertThat(settings.getEndpoint()).isEqualTo("europe-west1-aiplatform.googleapis.com:443");
			});
	}

	@Test
	void credentialsUriKeepsApiEndpoint() {
		this.contextRunner
			.withPropertyValues("spring.ai.vertex.ai.embedding.credentials-uri=classpath:fake-credentials.json",
					"spring.ai.vertex.ai.embedding.api-endpoint=custom.example.com:443")
			.run(context -> {
				PredictionServiceSettings settings = context.getBean(VertexAiEmbeddingConnectionDetails.class)
					.getPredictionServiceSettings();
				assertThat(settings.getCredentialsProvider()).isInstanceOf(FixedCredentialsProvider.class);
				assertThat(settings.getEndpoint()).isEqualTo("custom.example.com:443");
			});
	}

	@Test
	void defaultCredentialsProviderIsUsedWithoutCredentialsUri() {
		this.contextRunner.run(context -> {
			PredictionServiceSettings settings = context.getBean(VertexAiEmbeddingConnectionDetails.class)
				.getPredictionServiceSettings();
			assertThat(settings.getCredentialsProvider())
				.isEqualTo(PredictionServiceSettings.defaultCredentialsProviderBuilder().build());
			assertThat(settings.getEndpoint()).isEqualTo("europe-west1-aiplatform.googleapis.com:443");
		});
	}

	@Test
	void missingCredentialsFileFails() {
		this.contextRunner
			.withPropertyValues("spring.ai.vertex.ai.embedding.credentials-uri=classpath:missing-credentials.json")
			.run(context -> {
				assertThat(context).hasFailed();
				assertThat(context.getStartupFailure()).rootCause()
					.isInstanceOf(FileNotFoundException.class)
					.hasMessageContaining("missing-credentials.json");
			});
	}

}
