package com.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.project.model.AIHistory;

public interface AIHistoryRepo extends JpaRepository<AIHistory, Long> {

}
