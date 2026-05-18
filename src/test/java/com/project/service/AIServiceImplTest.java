package com.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.dto.ResumeResponse;
import org.junit.jupiter.api.Test;

class AIServiceImplTest {

	private final AIServiceImpl service = new AIServiceImpl(null, null, new ObjectMapper(), "test-key");

	@Test
	void parsesStructuredAiResponse() {
		String aiResult = """
				{
				  "atsScore": "86%",
				  "atsStatus": "PASS",
				  "missingSkills": ["AWS", "Docker"],
				  "suggestions": ["Add cloud deployment achievements"],
				  "overallAnalysis": "Strong match for the role."
				}
				""";

		ResumeResponse response = service.parseAiResponse(aiResult);

		assertEquals("86%", response.getAtsScore());
		assertEquals("PASS", response.getAtsStatus());
		assertTrue(response.getMissingSkills().contains("AWS"));
	}

	@Test
	void buildsPromptWithPercentageSchema() {
		String prompt = service.buildPrompt(
				"Java developer with Spring Boot and REST APIs",
				"Backend role requiring Java, Spring Boot, REST APIs, and SQL");

		assertTrue(prompt.contains("\"atsScore\": \"0-100%\""));
		assertTrue(prompt.contains("Java developer with Spring Boot and REST APIs"));
	}

	@Test
	void extractsTextFromGeminiResponse() {
		String geminiResponse = """
				{
				  "candidates": [
				    {
				      "content": {
				        "parts": [
				          {
				            "text": "{\\"atsScore\\":\\"70%\\",\\"atsStatus\\":\\"PASS\\",\\"missingSkills\\":[\\"Kubernetes\\"],\\"suggestions\\":[\\"Add container orchestration work\\"],\\"overallAnalysis\\":\\"Good backend fit.\\"}"
				          }
				        ]
				      }
				    }
				  ]
				}
				""";

		String text = service.extractGeminiText(geminiResponse);

		assertTrue(text.contains("\"atsScore\":\"70%\""));
	}
}
