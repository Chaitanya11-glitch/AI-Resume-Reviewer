package com.project.controller;

import com.project.dto.ResumeRequest;
import com.project.dto.ResumeResponse;
import com.project.model.AIHistory;
import com.project.repository.AIHistoryRepo;
import com.project.service.IAIService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AIController {
	
	private final IAIService aiService;
	private final AIHistoryRepo aiHistoryRepo;

	public AIController(IAIService aiService, AIHistoryRepo aiHistoryRepo) {
		this.aiService = aiService;
		this.aiHistoryRepo = aiHistoryRepo;
	}
	
	@PostMapping("/analyze")
    public ResumeResponse analyzeResume(@Valid @RequestBody ResumeRequest request) {

        return aiService.analyzeResume(request.getResume(),request.getJobDescription());
    }

	@GetMapping("/history")
	public List<AIHistory> getHistory() {
		return aiHistoryRepo.findAll();
	}

}
