package com.live.main.common.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Log4j2
@Configuration
@RequiredArgsConstructor
public class AWSConfig {

  @Value("${spring.cloud.aws.region.static}")
  private String region;

  // S3Template(업로드)와 같은 자격 증명을 사용한다.
  // 지정하지 않으면 기본 자격 증명 체인(~/.aws/credentials 등)을 타서 다른 키(R2 등)로 서명될 수 있다.
  @Value("${spring.cloud.aws.credentials.access-key}")
  private String accessKey;

  @Value("${spring.cloud.aws.credentials.secret-key}")
  private String secretKey;

  @Bean("awsPresigner")
  @Primary
  public S3Presigner awsPresigner() {
    log.info("AWS S3 Presigner initialized with region: {}", region);
    return S3Presigner.builder()
             .region(Region.of(region))
             .credentialsProvider(
               StaticCredentialsProvider.create(
                 AwsBasicCredentials.create(accessKey, secretKey)
               )
             )
             .build();
  }
}
