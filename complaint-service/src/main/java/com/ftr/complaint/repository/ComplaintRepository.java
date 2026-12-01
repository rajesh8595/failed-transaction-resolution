package com.ftr.complaint.repository;

import com.ftr.complaint.entity.Complaint;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintRepository extends JpaRepository<Complaint, UUID> {
}
