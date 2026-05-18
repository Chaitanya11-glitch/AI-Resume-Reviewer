package com.project.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.dto.ResumeResponse;
import com.project.model.AIHistory;
import com.project.repository.AIHistoryRepo;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class AIServiceImpl implements IAIService {

	private final AIHistoryRepo aiHistoryRepo;
	private final RestTemplate restTemplate;
	private final ObjectMapper objectMapper;
	private final String apiKey;

	public AIServiceImpl(
			AIHistoryRepo aiHistoryRepo,
			RestTemplate restTemplate,
			ObjectMapper objectMapper,
			@Value("${gemini.api.key}") String apiKey) {
		this.aiHistoryRepo = aiHistoryRepo;
		this.restTemplate = restTemplate;
		this.objectMapper = objectMapper;
		this.apiKey = apiKey;
	}

	@Override
	public ResumeResponse analyzeResume(String resume, String jobDescription) {
		String prompt = buildPrompt(resume, jobDescription);
		String aiResult = callGemini(prompt);
		ResumeResponse response = parseAiResponse(aiResult);
		if (isAiServiceFailure(response)) {
			response = buildFallbackResponse(resume, jobDescription, response.getOverallAnalysis());
		}

		AIHistory history = new AIHistory();
		history.setResume(resume);
		history.setJobDescription(jobDescription);
		history.setAiResponse(response.getOverallAnalysis());
		history.setAtsScore(response.getAtsScore());
		history.setAtsStatus(response.getAtsStatus());
		history.setCreatedAt(LocalDateTime.now());
		aiHistoryRepo.save(history);

		return response;
	}

	String buildPrompt(String resume, String jobDescription) {
		return """
				You are an expert ATS resume reviewer.

				Analyze the resume against the job description and return only valid JSON.
				Do not include markdown, code fences, or extra commentary.

				JSON schema:
				{
				  "atsScore": "0-100%%",
				  "atsStatus": "PASS or FAIL",
				  "missingSkills": ["skill"],
				  "suggestions": ["resume improvement"],
				  "overallAnalysis": "short professional analysis"
				}

				Resume:
				%s

				Job Description:
				%s
				""".formatted(resume, jobDescription);
	}

	public String callGemini(String prompt) {
		if (!StringUtils.hasText(apiKey)) {
			return """
					{
					  "atsScore": "0%",
					  "atsStatus": "FAIL",
					  "missingSkills": ["Gemini API key"],
					  "suggestions": ["Set the GEMINI_API_KEY environment variable before running analysis."],
					  "overallAnalysis": "AI analysis is not configured because the Gemini API key is missing."
					}
					""";
		}

		String url = "https://generativelanguage.googleapis.com/v1/models/gemini-2.0-flash:generateContent?key="
				+ apiKey;

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);

		Map<String, Object> body = Map.of(
				"contents", List.of(
						Map.of("parts", List.of(
								Map.of("text", prompt)))));

		HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

		try {
			ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
			return extractGeminiText(response.getBody());
		} catch (HttpClientErrorException.TooManyRequests e) {
			return errorJson("Gemini API quota exceeded. Try again later.");
		} catch (HttpClientErrorException.Unauthorized e) {
			return errorJson("Invalid Gemini API key.");
		} catch (RestClientException e) {
			return errorJson("Error calling Gemini API: " + e.getMessage());
		}
	}

	String extractGeminiText(String responseBody) {
		try {
			JsonNode root = objectMapper.readTree(responseBody);
			JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
			if (textNode.isTextual()) {
				return textNode.asText();
			}
		} catch (JsonProcessingException ignored) {
			return errorJson("Gemini returned an unreadable response.");
		}

		return errorJson("Gemini returned an empty response.");
	}

	ResumeResponse parseAiResponse(String aiResult) {
		try {
			String json = extractJsonObject(aiResult);
			return objectMapper.readValue(json, ResumeResponse.class);
		} catch (JsonProcessingException e) {
			ResumeResponse fallback = new ResumeResponse();
			fallback.setAtsScore("0%");
			fallback.setAtsStatus("FAIL");
			fallback.setMissingSkills(List.of("Structured AI response"));
			fallback.setSuggestions(List.of("Try again or review the raw AI output."));
			fallback.setOverallAnalysis(aiResult);
			return fallback;
		}
	}

	private String extractJsonObject(String text) {
		int start = text.indexOf('{');
		int end = text.lastIndexOf('}');
		if (start >= 0 && end > start) {
			return text.substring(start, end + 1);
		}
		return text;
	}

	private String errorJson(String message) {
		try {
			return objectMapper.writeValueAsString(Map.of(
					"atsScore", "0%",
					"atsStatus", "FAIL",
					"missingSkills", List.of("AI service"),
					"suggestions", List.of(message),
					"overallAnalysis", message));
		} catch (JsonProcessingException e) {
			return "{\"atsScore\":\"0%\",\"atsStatus\":\"FAIL\",\"missingSkills\":[\"AI service\"],"
					+ "\"suggestions\":[\"AI service error\"],\"overallAnalysis\":\"AI service error\"}";
		}
	}

	private boolean isAiServiceFailure(ResumeResponse response) {
		return "FAIL".equalsIgnoreCase(response.getAtsStatus())
				&& response.getMissingSkills() != null
				&& response.getMissingSkills().contains("AI service");
	}

	private ResumeResponse buildFallbackResponse(String resume, String jobDescription, String aiErrorMessage) {
		Set<String> resumeKeywords = extractKeywords(resume);
		Set<String> jobKeywords = extractKeywords(jobDescription);

		List<String> missingSkills = jobKeywords.stream()
				.filter(keyword -> !resumeKeywords.contains(keyword))
				.limit(10)
				.toList();

		long matchedSkills = jobKeywords.stream()
				.filter(resumeKeywords::contains)
				.count();

		int score = jobKeywords.isEmpty()
				? 0
				: Math.round((matchedSkills * 100.0f) / jobKeywords.size());

		ResumeResponse fallback = new ResumeResponse();
		fallback.setAtsScore(score + "%");
		fallback.setAtsStatus(score >= 60 ? "PASS" : "FAIL");
		fallback.setMissingSkills(missingSkills);
		fallback.setSuggestions(buildFallbackSuggestions(missingSkills));
		fallback.setOverallAnalysis(
				"Gemini was unavailable, so this response used local keyword matching. "
						+ "Matched " + matchedSkills + " of " + jobKeywords.size()
						+ " job keywords. AI service message: " + aiErrorMessage);

		return fallback;
	}

	private List<String> buildFallbackSuggestions(List<String> missingSkills) {
		if (missingSkills.isEmpty()) {
			return List.of(
					"Add measurable achievements with project impact, scale, or performance improvements.",
					"Include role-specific keywords naturally in experience bullet points.");
		}

		return missingSkills.stream()
				.map(skill -> "Add relevant experience or project details for " + skill + ".")
				.limit(5)
				.toList();
	}

	private Set<String> extractKeywords(String text) {
		Set<String> stopWords = Set.of(
				"and", "or", "with", "for", "the", "a", "an", "to", "of", "in", "on",
				"is", "are", "be", "as", "by", "from", "this", "that", "looking", "developer");

		return Arrays.stream(text.toLowerCase().split("[^a-z0-9+#.]+"))
				.filter(word -> word.length() > 2)
				.filter(word -> !stopWords.contains(word))
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}
}
