package com.project.service;

import com.project.dto.ResumeResponse;

public interface IAIService {

	ResumeResponse analyzeResume(String resume,String jobDescription);
	
}
