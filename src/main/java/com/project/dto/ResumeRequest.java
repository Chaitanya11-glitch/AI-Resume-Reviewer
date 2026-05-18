package com.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ResumeRequest {
	
	@NotBlank(message = "Resume content is required")
	@Size(min = 20, message = "Resume content must be at least 20 characters")
	private String resume;

	@NotBlank(message = "Job description is required")
	@Size(min = 20, message = "Job description must be at least 20 characters")
    private String jobDescription;
    
	public ResumeRequest() {
		super();
		// TODO Auto-generated constructor stub
	}

	public ResumeRequest(String resume, String jobDescription) {
		super();
		this.resume = resume;
		this.jobDescription = jobDescription;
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

	@Override
	public String toString() {
		return "ResumeRequest [resume=" + resume + ", jobDescription=" + jobDescription + "]";
	}
    
    

}
