package com.ftr.agents.config;

import com.ftr.common.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final int PARTITIONS = 3;
    private static final String DLT_SUFFIX = "-dlt";

    /**
     * An agent that throws (model error, tool outage) is retried twice, 5s apart. After
     * that the event goes to "<topic>-dlt" and the consumer moves on, so one bad complaint
     * cannot block the partition. The recoverer writes to the same partition number, which
     * is why the dead-letter topics below have the same partition count as their sources.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> template) {
        return new DefaultErrorHandler(new DeadLetterPublishingRecoverer(template), new FixedBackOff(5000L, 2));
    }

    @Bean
    KafkaAdmin.NewTopics agentTopics() {
        return new KafkaAdmin.NewTopics(
                topic(Topics.COMPLAINT_RECEIVED),
                topic(Topics.COMPLAINT_TRIAGED),
                topic(Topics.INVESTIGATION_COMPLETED),
                topic(Topics.COMPLAINT_RESOLVED),
                topic(Topics.COMPLAINT_RECEIVED + DLT_SUFFIX),
                topic(Topics.COMPLAINT_TRIAGED + DLT_SUFFIX),
                topic(Topics.INVESTIGATION_COMPLETED + DLT_SUFFIX));
    }

    private static NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(PARTITIONS).replicas(1).build();
    }
}
