package com.ftr.complaint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.ftr.common.events.ComplaintReceivedEvent;
import com.ftr.common.events.ComplaintResolvedEvent;
import com.ftr.common.events.ResolutionAction;
import com.ftr.common.events.Topics;
import com.ftr.complaint.dto.ComplaintDtos.ComplaintResponse;
import com.ftr.complaint.dto.ComplaintDtos.CreateComplaintRequest;
import com.ftr.complaint.entity.ComplaintStatus;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** Runs against real Postgres and Kafka containers: needs Docker. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers
class ComplaintFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.9.1");

    @Autowired
    TestRestTemplate rest;

    @Autowired
    KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void complaintIsPublishedThenClosedByResolutionEvent() {
        CreateComplaintRequest request = new CreateComplaintRequest("cust-1", "ORD-1001", "pay_1001",
                new BigDecimal("1499.00"), "INR", "Money was debited but my order still shows pending.");

        ResponseEntity<ComplaintResponse> created = rest.postForEntity("/api/complaints", request,
                ComplaintResponse.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        ComplaintResponse complaint = created.getBody();
        assertThat(complaint).isNotNull();
        assertThat(complaint.status()).isEqualTo(ComplaintStatus.RECEIVED);

        ComplaintReceivedEvent published = readReceivedEvent();
        assertThat(published.complaintId()).isEqualTo(complaint.id());
        assertThat(published.orderId()).isEqualTo("ORD-1001");

        kafkaTemplate.send(Topics.COMPLAINT_RESOLVED, complaint.id().toString(), new ComplaintResolvedEvent(
                complaint.id(), "ORD-1001", ResolutionAction.CONFIRM_ORDER, "payment captured",
                "Your order is confirmed.", Instant.now()));

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            ComplaintResponse current = rest.getForObject("/api/complaints/{id}", ComplaintResponse.class,
                    complaint.id());
            assertThat(current.status()).isEqualTo(ComplaintStatus.RESOLVED);
            assertThat(current.resolutionAction()).isEqualTo(ResolutionAction.CONFIRM_ORDER);
            assertThat(current.customerMessage()).isEqualTo("Your order is confirmed.");
        });
    }

    @Test
    void blankDescriptionIsRejected() {
        CreateComplaintRequest request = new CreateComplaintRequest("cust-1", null, null, null, null, " ");

        ResponseEntity<String> response = rest.postForEntity("/api/complaints", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ComplaintReceivedEvent readReceivedEvent() {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "complaint-flow-it",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        JsonDeserializer<ComplaintReceivedEvent> valueDeserializer = new JsonDeserializer<>(
                ComplaintReceivedEvent.class);
        valueDeserializer.addTrustedPackages("com.ftr.common.events");

        try (Consumer<String, ComplaintReceivedEvent> consumer = new DefaultKafkaConsumerFactory<>(props,
                new StringDeserializer(), valueDeserializer).createConsumer()) {
            consumer.subscribe(List.of(Topics.COMPLAINT_RECEIVED));
            Instant deadline = Instant.now().plusSeconds(30);
            while (Instant.now().isBefore(deadline)) {
                for (ConsumerRecord<String, ComplaintReceivedEvent> record : consumer.poll(Duration.ofMillis(500))) {
                    return record.value();
                }
            }
        }
        throw new AssertionError("No event on " + Topics.COMPLAINT_RECEIVED + " within 30s");
    }
}
