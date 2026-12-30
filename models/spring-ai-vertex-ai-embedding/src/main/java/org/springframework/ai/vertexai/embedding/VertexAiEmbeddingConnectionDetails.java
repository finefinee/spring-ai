/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.ai.vertexai.embedding;

import java.io.IOException;

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.aiplatform.v1.EndpointName;
import com.google.cloud.aiplatform.v1.PredictionServiceSettings;
import com.google.cloud.aiplatform.v1.stub.PredictionServiceStubSettings;
import org.jspecify.annotations.Nullable;

import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * VertexAiEmbeddingConnectionDetails represents the details of a connection to the Vertex
 * AI embedding service. It provides methods to access the project ID, location,
 * publisher, and PredictionServiceSettings.
 *
 * @author Christian Tzolov
 * @author Mark Pollack
 * @author Ilayaperumal Gopinathan
 * @since 1.0.0
 */
public class VertexAiEmbeddingConnectionDetails {

	public static final String DEFAULT_ENDPOINT = "us-central1-aiplatform.googleapis.com:443";

	public static final String DEFAULT_ENDPOINT_SUFFIX = "-aiplatform.googleapis.com:443";

	public static final String DEFAULT_PUBLISHER = "google";

	private static final String DEFAULT_LOCATION = "us-central1";

	/**
	 * Your project ID.
	 */
	private final String projectId;

	/**
	 * A location is a <a href="https://cloud.google.com/about/locations?hl=en">region</a>
	 * you can specify in a request to control where data is stored at rest. For a list of
	 * available regions, see <a href=
	 * "https://cloud.google.com/vertex-ai/generative-ai/docs/learn/locations?hl=en">Generative
	 * AI on Vertex AI locations</a>.
	 */
	private final String location;

	private final String publisher;

	private final PredictionServiceSettings predictionServiceSettings;

	public VertexAiEmbeddingConnectionDetails(String projectId, String location, String publisher,
			PredictionServiceSettings predictionServiceSettings) {
		this.projectId = projectId;
		this.location = location;
		this.publisher = publisher;
		this.predictionServiceSettings = predictionServiceSettings;
	}

	public static Builder builder() {
		return new Builder();
	}

	public String getProjectId() {
		return this.projectId;
	}

	public String getLocation() {
		return this.location;
	}

	public String getPublisher() {
		return this.publisher;
	}

	public EndpointName getEndpointName(String modelName) {
		return EndpointName.ofProjectLocationPublisherModelName(this.projectId, this.location, this.publisher,
				modelName);
	}

	public PredictionServiceSettings getPredictionServiceSettings() {
		return this.predictionServiceSettings;
	}

	public static final class Builder {

		/**
		 * The Vertex AI embedding endpoint.
		 */
		private @Nullable String endpoint;

		/**
		 * Your project ID.
		 */
		@SuppressWarnings("NullAway.Init")
		private String projectId;

		/**
		 * A location is a
		 * <a href="https://cloud.google.com/about/locations?hl=en">region</a> you can
		 * specify in a request to control where data is stored at rest. For a list of
		 * available regions, see <a href=
		 * "https://cloud.google.com/vertex-ai/generative-ai/docs/learn/locations?hl=en">Generative
		 * AI on Vertex AI locations</a>.
		 */
		private @Nullable String location;

		/**
		 *
		 */
		private @Nullable String publisher;

		/**
		 * Google credentials used to authenticate, instead of the Application Default
		 * Credentials.
		 */
		private @Nullable GoogleCredentials credentials;

		/**
		 * Allows the connection settings to be customized
		 */
		private @Nullable PredictionServiceSettings predictionServiceSettings;

		public Builder apiEndpoint(String endpoint) {
			this.endpoint = endpoint;
			return this;
		}

		public Builder projectId(String projectId) {
			this.projectId = projectId;
			return this;
		}

		public Builder location(String location) {
			this.location = location;
			return this;
		}

		public Builder publisher(String publisher) {
			this.publisher = publisher;
			return this;
		}

		/**
		 * Sets the {@link GoogleCredentials} used to authenticate. Application Default
		 * Credentials are used when unset. Credentials that require scopes but have none
		 * get the default scopes of the prediction service. As with the Application
		 * Default Credentials, service account credentials authenticate with self-signed
		 * JWTs, unless they use domain-wide delegation.
		 * <p>
		 * Ignored if custom {@link #predictionServiceSettings(PredictionServiceSettings)
		 * PredictionServiceSettings} are provided.
		 * @param credentials the Google credentials
		 * @return this builder
		 * @since 2.1.2
		 */
		public Builder credentials(@Nullable GoogleCredentials credentials) {
			this.credentials = credentials;
			return this;
		}

		/**
		 * Sets custom {@link PredictionServiceSettings}. If provided, they are used as is
		 * and take precedence over {@link #apiEndpoint(String)} and
		 * {@link #credentials(GoogleCredentials)}.
		 * @param predictionServiceSettings the custom prediction service settings
		 * @return this builder
		 */
		public Builder predictionServiceSettings(PredictionServiceSettings predictionServiceSettings) {
			this.predictionServiceSettings = predictionServiceSettings;
			return this;
		}

		public VertexAiEmbeddingConnectionDetails build() {
			if (!StringUtils.hasText(this.endpoint)) {
				if (!StringUtils.hasText(this.location)) {
					this.endpoint = DEFAULT_ENDPOINT;
					this.location = DEFAULT_LOCATION;
				}
				else {
					this.endpoint = this.location + DEFAULT_ENDPOINT_SUFFIX;
				}
			}

			if (!StringUtils.hasText(this.publisher)) {
				this.publisher = DEFAULT_PUBLISHER;
			}

			if (this.predictionServiceSettings == null) {
				try {
					PredictionServiceSettings.Builder settingsBuilder = PredictionServiceSettings.newBuilder()
						.setEndpoint(this.endpoint);
					if (this.credentials != null) {
						settingsBuilder.setCredentialsProvider(
								FixedCredentialsProvider.create(prepareCredentials(this.credentials)));
					}
					this.predictionServiceSettings = settingsBuilder.build();
				}
				catch (IOException e) {
					throw new RuntimeException(e);
				}
			}

			Assert.state(this.location != null, "location must not be null");
			return new VertexAiEmbeddingConnectionDetails(this.projectId, this.location, this.publisher,
					this.predictionServiceSettings);
		}

		/**
		 * Applies what the default {@code GoogleCredentialsProvider} does and
		 * {@link FixedCredentialsProvider} does not: the service scopes, and self-signed
		 * JWTs for service accounts.
		 */
		private static GoogleCredentials prepareCredentials(GoogleCredentials credentials) {
			GoogleCredentials scoped = credentials.createScopedRequired()
					? credentials.createScoped(PredictionServiceStubSettings.getDefaultServiceScopes()) : credentials;
			return scoped instanceof ServiceAccountCredentials serviceAccount
					? serviceAccount.createWithUseJwtAccessWithScope(true) : scoped;
		}

	}

}
