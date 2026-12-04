package com.aytekaksu.ticketflow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables @Async (Kafka and e-mail listeners run off the request thread) and
 * @Scheduled (periodic SLA breach check).
 */
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncConfig {
}
