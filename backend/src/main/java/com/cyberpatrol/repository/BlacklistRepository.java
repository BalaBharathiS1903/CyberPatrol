package com.cyberpatrol.repository;

import com.cyberpatrol.model.BlacklistRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BlacklistRepository extends JpaRepository<BlacklistRecord, Long> {
    List<BlacklistRecord> findByIndicatorValueIgnoreCaseOrDomainIgnoreCase(String indicatorValue, String domain);
}
