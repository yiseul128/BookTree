package com.booktree.storage;

import java.net.URI;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

/** Sets up the AWS S3 client to talk to Cloudflare R2, which has an S3-compatible API. */
@Configuration
@EnableConfigurationProperties(R2Properties.class)
public class R2Config {

	@Bean
	S3Client s3Client(R2Properties properties) {
		return S3Client.builder()
				.endpointOverride(URI.create(properties.endpoint()))
				.region(Region.of("auto"))
				.credentialsProvider(StaticCredentialsProvider.create(
						AwsBasicCredentials.create(properties.accessKeyId(), properties.secretAccessKey())))
				// R2 rejects the signature of chunked uploads, which the SDK uses by default.
				.serviceConfiguration(S3Configuration.builder()
						.pathStyleAccessEnabled(true)
						.chunkedEncodingEnabled(false)
						.build())
				// R2 doesn't document support for the checksums the SDK adds by default.
				.requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
				.responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
				.build();
	}

}
