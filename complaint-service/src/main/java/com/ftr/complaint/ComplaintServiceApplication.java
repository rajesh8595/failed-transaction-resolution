package com.ftr.complaint;

import com.ftr.common.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class ComplaintServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ComplaintServiceApplication.class, args);
    }

    @Bean
    NewTopic complaintReceivedTopic() {
        return TopicBuilder.name(Topics.COMPLAINT_RECEIVED).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic complaintResolvedTopic() {
        return TopicBuilder.name(Topics.COMPLAINT_RESOLVED).partitions(3).replicas(1).build();
    }
}
