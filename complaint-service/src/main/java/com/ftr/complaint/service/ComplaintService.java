package com.ftr.complaint.service;

import com.ftr.common.events.ComplaintReceivedEvent;
import com.ftr.common.events.ComplaintResolvedEvent;
import com.ftr.common.events.Topics;
import com.ftr.complaint.dto.ComplaintDtos.CreateComplaintRequest;
import com.ftr.complaint.entity.Complaint;
import com.ftr.complaint.repository.ComplaintRepository;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComplaintService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);

    private final ComplaintRepository repository;
    private final KafkaTemplate<String, Object> kafka;

    public ComplaintService(ComplaintRepository repository, KafkaTemplate<String, Object> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    /**
     * Saves the complaint and hands it to the agents. The send happens inside the
     * transaction, so a broker failure rolls the insert back; a commit failure after a
     * successful send can still leave an event without a row. A transactional outbox
     * closes that gap if it ever matters.
     */
    @Transactional
    public Complaint create(CreateComplaintRequest request) {
        Complaint complaint = repository.save(new Complaint(UUID.randomUUID(), request.customerId(),
                request.orderId(), request.paymentId(), request.amount(), request.currency(),
                request.description()));

        kafka.send(Topics.COMPLAINT_RECEIVED, complaint.getId().toString(), new ComplaintReceivedEvent(
                complaint.getId(), complaint.getCustomerId(), complaint.getOrderId(), complaint.getPaymentId(),
                complaint.getAmount(), complaint.getCurrency(), complaint.getDescription(),
                complaint.getCreatedAt())).join();
        return complaint;
    }

    @Transactional(readOnly = true)
    public Optional<Complaint> find(UUID id) {
        return repository.findById(id);
    }

    @KafkaListener(topics = Topics.COMPLAINT_RESOLVED)
    @Transactional
    public void onResolved(ComplaintResolvedEvent event) {
        repository.findById(event.complaintId()).ifPresentOrElse(
                complaint -> {
                    complaint.resolve(event.action(), event.orderId(), event.rationale(), event.customerMessage());
                    log.info("Complaint {} closed with {}", event.complaintId(), event.action());
                },
                () -> log.warn("Resolution received for unknown complaint {}", event.complaintId()));
    }
}
