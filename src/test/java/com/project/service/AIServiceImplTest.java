package com.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
				  "passesAtsWithoutChanges": true,
				  "decisionSummary": "The resume should pass ATS for this role.",
				  "requiredExperience": "5+ years",
				  "candidateExperience": "6+ years",
				  "experienceMatch": true,
				  "missingSkills": ["AWS", "Docker"],
				  "skillsToAdd": ["AWS", "Docker"],
				  "changesNeeded": ["Add deployment details"],
				  "suggestions": ["Add cloud deployment achievements"],
				  "overallAnalysis": "Strong match for the role."
				}
				""";

		ResumeResponse response = service.parseAiResponse(aiResult);

		assertEquals("86%", response.getAtsScore());
		assertEquals("PASS", response.getAtsStatus());
		assertTrue(response.isPassesAtsWithoutChanges());
		assertEquals("5+ years", response.getRequiredExperience());
		assertTrue(response.isExperienceMatch());
		assertTrue(response.getMissingSkills().contains("AWS"));
	}

	@Test
	void buildsPromptWithPercentageSchema() {
		String prompt = service.buildPrompt(
				"Java developer with Spring Boot and REST APIs",
				"Backend role requiring Java, Spring Boot, REST APIs, and SQL");

		assertTrue(prompt.contains("\"atsScore\": \"0-100%\""));
		assertTrue(prompt.contains("\"passesAtsWithoutChanges\": true"));
		assertTrue(prompt.contains("\"requiredExperience\": \"required years from job description or Not specified\""));
		assertTrue(prompt.contains("\"skillsToAdd\": [\"skill or keyword to add\"]"));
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

	@Test
	void fallbackIgnoresNonTechnicalJobWords() {
		var skills = service.extractKeywords(
				"Create alert search sign register language software developer 00092 Tysons Kafka AWS Docker");

		assertFalse(skills.contains("create"));
		assertFalse(skills.contains("tysons"));
		assertTrue(skills.contains("kafka"));
		assertTrue(skills.contains("aws"));
		assertTrue(skills.contains("docker"));
	}

	@Test
	void extractsBroadTechnologySkillsAndYears() {
		var skills = service.extractKeywords(
				"Need 7+ years with COBOL, mainframe, Salesforce, React, Terraform, SAP HANA and PySpark");

		assertTrue(skills.contains("cobol"));
		assertTrue(skills.contains("mainframe"));
		assertTrue(skills.contains("salesforce"));
		assertTrue(skills.contains("react"));
		assertTrue(skills.contains("terraform"));
		assertTrue(skills.contains("sap"));
		assertTrue(skills.contains("spark"));
		assertEquals(7, service.extractYears("Need 7+ years with COBOL and mainframe"));
	}
}
