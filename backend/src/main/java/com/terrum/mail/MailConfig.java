package com.terrum.mail;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
@Configuration @EnableConfigurationProperties(TerrumMailProperties.class) class MailConfig {}
