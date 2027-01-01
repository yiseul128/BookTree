package com.booktree.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * Connection settings for the Cloudflare R2 bucket. The app doesn't start if one is missing.
 *
 * @param endpoint the account's S3 endpoint, without the bucket name
 */
@Validated
@ConfigurationProperties("booktree.r2")
public record R2Properties(
		@NotBlank(message = "R2_ENDPOINT is not set. See README.md.") String endpoint,
		@NotBlank(message = "R2_BUCKET is not set. See README.md.") String bucket,
		@NotBlank(message = "R2_ACCESS_KEY_ID is not set. See README.md.") String accessKeyId,
		@NotBlank(message = "R2_SECRET_ACCESS_KEY is not set. See README.md.") String secretAccessKey) {
}
