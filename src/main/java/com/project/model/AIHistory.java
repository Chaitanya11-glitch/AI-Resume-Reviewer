package com.project.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;


@Entity
@Table(name = "ai_history")
public class AIHistory {
	
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
   
    @Lob
    @Column(columnDefinition = "TEXT")
    private String resume;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String jobDescription;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String aiResponse;


    private String atsScore;

    private String atsStatus;

    private LocalDateTime createdAt;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getResume() {
		return resume;
	}

	public void setResume(String resume) {
		this.resume = resume;
	}

	public String getJobDescription() {
		return jobDescription;
	}

	public void setJobDescription(String jobDescription) {
		this.jobDescription = jobDescription;
	}

	public String getAiResponse() {
		return aiResponse;
	}

	public void setAiResponse(String aiResponse) {
		this.aiResponse = aiResponse;
	}

	public String getAtsScore() {
		return atsScore;
	}

	public void setAtsScore(String atsScore) {
		this.atsScore = atsScore;
	}

	public String getAtsStatus() {
		return atsStatus;
	}

	public void setAtsStatus(String atsStatus) {
		this.atsStatus = atsStatus;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public AIHistory(String resume, String jobDescription, String aiResponse, String atsScore, String atsStatus,
			LocalDateTime createdAt) {
		super();
		this.resume = resume;
		this.jobDescription = jobDescription;
		this.aiResponse = aiResponse;
		this.atsScore = atsScore;
		this.atsStatus = atsStatus;
		this.createdAt = createdAt;
	}

	public AIHistory() {
		super();
		// TODO Auto-generated constructor stub
	}

	@Override
	public String toString() {
		return "AIHistory [id=" + id + ", resume=" + resume + ", jobDescription=" + jobDescription + ", aiResponse="
				+ aiResponse + ", atsScore=" + atsScore + ", atsStatus=" + atsStatus + ", createdAt=" + createdAt + "]";
	}
    
}
