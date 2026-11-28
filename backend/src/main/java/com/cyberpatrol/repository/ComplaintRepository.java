package com.cyberpatrol.repository;

import com.cyberpatrol.model.Complaint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    Optional<Complaint> findByAcknowledgementNo(String acknowledgementNo);
    boolean existsByAcknowledgementNo(String acknowledgementNo);
}
