package com.project.controller;

import com.project.dto.ResumeRequest;
import com.project.dto.ResumeResponse;
import com.project.model.AIHistory;
import com.project.repository.AIHistoryRepo;
import com.project.service.FileTextExtractor;
import com.project.service.IAIService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
public class AIController {
	
	private final IAIService aiService;
	private final AIHistoryRepo aiHistoryRepo;
	private final FileTextExtractor fileTextExtractor;

	public AIController(IAIService aiService, AIHistoryRepo aiHistoryRepo, FileTextExtractor fileTextExtractor) {
		this.aiService = aiService;
		this.aiHistoryRepo = aiHistoryRepo;
		this.fileTextExtractor = fileTextExtractor;
	}
	
	@PostMapping("/analyze")
    public ResumeResponse analyzeResume(@Valid @RequestBody ResumeRequest request) {

        return aiService.analyzeResume(request.getResume(),request.getJobDescription());
    }

	@PostMapping(value = "/analyze-text", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	public ResumeResponse analyzeResumeText(
			@RequestParam("resume")
			@NotBlank(message = "Resume content is required")
			@Size(min = 20, message = "Resume content must be at least 20 characters")
			String resume,
			@RequestParam("jobDescription")
			@NotBlank(message = "Job description is required")
			@Size(min = 20, message = "Job description must be at least 20 characters")
			String jobDescription) {

		return aiService.analyzeResume(resume, jobDescription);
	}

	@PostMapping(value = "/analyze-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResumeResponse analyzeResumeFile(
			@RequestParam("resumeFile") MultipartFile resumeFile,
			@RequestParam("jobDescription")
			@NotBlank(message = "Job description is required")
			@Size(min = 20, message = "Job description must be at least 20 characters")
			String jobDescription) {

		String resumeText = fileTextExtractor.extractResumeText(resumeFile);
		return aiService.analyzeResume(resumeText, jobDescription);
	}

	@GetMapping("/history")
	public List<AIHistory> getHistory() {
		return aiHistoryRepo.findAll();
	}

}
