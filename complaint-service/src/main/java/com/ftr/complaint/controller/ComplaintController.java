package com.ftr.complaint.controller;

import com.ftr.complaint.dto.ComplaintDtos.ComplaintResponse;
import com.ftr.complaint.dto.ComplaintDtos.CreateComplaintRequest;
import com.ftr.complaint.service.ComplaintService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService service;

    public ComplaintController(ComplaintService service) {
        this.service = service;
    }

    /** 202: the complaint is recorded; resolution happens asynchronously. Poll the GET for the outcome. */
    @PostMapping
    public ResponseEntity<ComplaintResponse> create(@Valid @RequestBody CreateComplaintRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ComplaintResponse.from(service.create(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ComplaintResponse> get(@PathVariable UUID id) {
        return service.find(id)
                .map(ComplaintResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
