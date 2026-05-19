package com.project.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.dto.ResumeResponse;
import com.project.model.AIHistory;
import com.project.repository.AIHistoryRepo;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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

	private static final Map<String, List<String>> SKILL_KEYWORDS = createSkillKeywords();
	private static final Pattern YEARS_PATTERN = Pattern.compile(
			"(\\d{1,2})\\s*\\+?\\s*(?:years|year|yrs|yr)\\b|(?:minimum|min|at least)\\s*(\\d{1,2})\\b",
			Pattern.CASE_INSENSITIVE);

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

				Analyze whether this resume can pass ATS for the given job description without changes.
				Return only valid JSON. Do not include markdown, code fences, or extra commentary.
				Be specific about missing job skills and what the candidate should add or change.
				Do not include markdown, code fences, or extra commentary.

				JSON schema:
				{
				  "atsScore": "0-100%%",
				  "atsStatus": "PASS or FAIL",
				  "passesAtsWithoutChanges": true,
				  "decisionSummary": "clear one-sentence pass/fail decision",
				  "requiredExperience": "required years from job description or Not specified",
				  "candidateExperience": "candidate years from resume or Not specified",
				  "experienceMatch": true,
				  "missingSkills": ["skill"],
				  "skillsToAdd": ["skill or keyword to add"],
				  "changesNeeded": ["specific resume change needed and where to add it"],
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
					  "passesAtsWithoutChanges": false,
					  "decisionSummary": "Cannot complete AI ATS review because the Gemini API key is missing.",
					  "requiredExperience": "Not checked",
					  "candidateExperience": "Not checked",
					  "experienceMatch": false,
					  "missingSkills": ["Gemini API key"],
					  "skillsToAdd": [],
					  "changesNeeded": ["Set the GEMINI_API_KEY environment variable before running analysis."],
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
			fallback.setPassesAtsWithoutChanges(false);
			fallback.setDecisionSummary("Could not parse the AI response, so the resume cannot be marked as ATS-ready.");
			fallback.setRequiredExperience("Not checked");
			fallback.setCandidateExperience("Not checked");
			fallback.setExperienceMatch(false);
			fallback.setMissingSkills(List.of("Structured AI response"));
			fallback.setSkillsToAdd(List.of("Structured AI response"));
			fallback.setChangesNeeded(List.of("Try again or review the raw AI output."));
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
			return objectMapper.writeValueAsString(Map.ofEntries(
					Map.entry("atsScore", "0%"),
					Map.entry("atsStatus", "FAIL"),
					Map.entry("passesAtsWithoutChanges", false),
					Map.entry("decisionSummary", "AI ATS review could not be completed."),
					Map.entry("requiredExperience", "Not checked"),
					Map.entry("candidateExperience", "Not checked"),
					Map.entry("experienceMatch", false),
					Map.entry("missingSkills", List.of("AI service")),
					Map.entry("skillsToAdd", List.of()),
					Map.entry("changesNeeded", List.of(message)),
					Map.entry("suggestions", List.of(message)),
					Map.entry("overallAnalysis", message)));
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
		int requiredYears = extractYears(jobDescription);
		int candidateYears = extractYears(resume);

		List<String> missingSkills = jobKeywords.stream()
				.filter(keyword -> !resumeKeywords.contains(keyword))
				.limit(20)
				.toList();

		long matchedSkills = jobKeywords.stream()
				.filter(resumeKeywords::contains)
				.count();

		int skillScore = jobKeywords.isEmpty()
				? 0
				: Math.round((matchedSkills * 100.0f) / jobKeywords.size());
		boolean experienceMatch = requiredYears <= 0 || (candidateYears >= requiredYears);
		int score = requiredYears > 0
				? Math.round((skillScore * 0.8f) + (experienceMatch ? 20.0f : 0.0f))
				: skillScore;

		ResumeResponse fallback = new ResumeResponse();
		fallback.setAtsScore(score + "%");
		fallback.setAtsStatus(score >= 70 ? "PASS" : "FAIL");
		fallback.setPassesAtsWithoutChanges(score >= 70);
		fallback.setDecisionSummary(score >= 70
				? "This resume is likely to pass the local ATS skill and experience check without major changes."
				: "This resume is not likely to pass ATS without adding missing technical skills or clarifying experience.");
		fallback.setRequiredExperience(formatYears(requiredYears));
		fallback.setCandidateExperience(formatYears(candidateYears));
		fallback.setExperienceMatch(experienceMatch);
		fallback.setMissingSkills(missingSkills);
		fallback.setSkillsToAdd(missingSkills);
		fallback.setChangesNeeded(buildFallbackChanges(missingSkills, requiredYears, candidateYears));
		fallback.setSuggestions(buildFallbackSuggestions(missingSkills, requiredYears, candidateYears));
		fallback.setOverallAnalysis(
				"Gemini was unavailable, so this response used local technical skill and experience matching. "
						+ "Matched " + matchedSkills + " of " + jobKeywords.size() + " technical skills. "
						+ "Required experience: " + formatYears(requiredYears)
						+ "; candidate experience: " + formatYears(candidateYears)
						+ ". AI service message: " + aiErrorMessage);

		return fallback;
	}

	private List<String> buildFallbackSuggestions(List<String> missingSkills, int requiredYears, int candidateYears) {
		List<String> suggestions = new java.util.ArrayList<>();
		if (missingSkills.isEmpty()) {
			suggestions.add("Add measurable achievements with project impact, scale, or performance improvements.");
			suggestions.add("Keep role-specific technical keywords visible in the Skills and Experience sections.");
		} else {
			missingSkills.stream()
					.limit(8)
					.map(skill -> "Add " + skill + " only if you have used it; mention it in Skills and in a relevant project or work bullet.")
					.forEach(suggestions::add);
		}

		if (requiredYears > 0 && candidateYears < requiredYears) {
			suggestions.add("Clarify total professional experience near the resume summary, for example: "
					+ requiredYears + "+ years relevant experience if accurate.");
		}

		return suggestions;
	}

	private List<String> buildFallbackChanges(List<String> missingSkills, int requiredYears, int candidateYears) {
		List<String> changes = new java.util.ArrayList<>();
		if (missingSkills.isEmpty()) {
			changes.add("Keep the resume aligned to the job description and quantify project impact.");
		} else {
			missingSkills.stream()
					.limit(8)
					.map(skill -> "Add " + skill + " in the Skills section and add one Experience/Projects bullet showing how you used it.")
					.forEach(changes::add);
		}

		if (requiredYears > 0 && candidateYears < requiredYears) {
			changes.add("Add or clarify years of relevant experience in the Professional Summary and job experience dates.");
		}

		return changes;
	}

	int extractYears(String text) {
		Matcher matcher = YEARS_PATTERN.matcher(text);
		int maxYears = 0;
		while (matcher.find()) {
			String value = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
			if (value != null) {
				maxYears = Math.max(maxYears, Integer.parseInt(value));
			}
		}
		return maxYears;
	}

	private String formatYears(int years) {
		return years > 0 ? years + "+ years" : "Not specified";
	}

	Set<String> extractKeywords(String text) {
		String normalizedText = normalize(text);
		Set<String> matchedSkills = new LinkedHashSet<>();

		SKILL_KEYWORDS.forEach((skill, aliases) -> {
			boolean found = aliases.stream()
					.map(this::normalize)
					.anyMatch(alias -> containsSkill(normalizedText, alias));
			if (found) {
				matchedSkills.add(skill);
			}
		});

		return matchedSkills;
	}

	private boolean containsSkill(String text, String skill) {
		return text.contains(skill);
	}

	private String normalize(String text) {
		return " " + text.toLowerCase()
				.replaceAll("[^a-z0-9+#.]+", " ")
				.replaceAll("\\s+", " ")
				.trim() + " ";
	}

	private static Map<String, List<String>> createSkillKeywords() {
		Map<String, List<String>> skills = new LinkedHashMap<>();

		skills.put("java", List.of("java", "core java"));
		skills.put("spring boot", List.of("spring boot", "springboot"));
		skills.put("spring framework", List.of("spring framework", "spring mvc", "spring"));
		skills.put("rest api", List.of("rest api", "rest apis", "restful api", "restful services", "web services"));
		skills.put("microservices", List.of("microservices", "microservice architecture"));
		skills.put("hibernate", List.of("hibernate", "jpa", "spring data jpa"));
		skills.put("sql", List.of("sql"));
		skills.put("mysql", List.of("mysql"));
		skills.put("postgresql", List.of("postgresql", "postgres"));
		skills.put("oracle", List.of("oracle database", "oracle sql"));
		skills.put("mongodb", List.of("mongodb", "mongo db"));
		skills.put("redis", List.of("redis"));
		skills.put("kafka", List.of("kafka", "apache kafka"));
		skills.put("rabbitmq", List.of("rabbitmq", "rabbit mq"));
		skills.put("aws", List.of("aws", "amazon web services", "ec2", "s3", "lambda"));
		skills.put("azure", List.of("azure", "microsoft azure"));
		skills.put("gcp", List.of("gcp", "google cloud"));
		skills.put("docker", List.of("docker", "containerization"));
		skills.put("kubernetes", List.of("kubernetes", "k8s"));
		skills.put("jenkins", List.of("jenkins"));
		skills.put("git", List.of("git", "github", "gitlab", "bitbucket"));
		skills.put("maven", List.of("maven"));
		skills.put("gradle", List.of("gradle"));
		skills.put("junit", List.of("junit", "unit testing"));
		skills.put("mockito", List.of("mockito"));
		skills.put("javascript", List.of("javascript", "js"));
		skills.put("typescript", List.of("typescript", "ts"));
		skills.put("react", List.of("react", "react.js", "reactjs"));
		skills.put("angular", List.of("angular"));
		skills.put("html", List.of("html", "html5"));
		skills.put("css", List.of("css", "css3"));
		skills.put("python", List.of("python"));
		skills.put("node.js", List.of("node.js", "nodejs", "node"));
		skills.put("express.js", List.of("express.js", "expressjs", "express"));
		skills.put("linux", List.of("linux", "unix"));
		skills.put("agile", List.of("agile", "scrum"));
		skills.put("ci/cd", List.of("ci/cd", "cicd", "continuous integration", "continuous deployment"));
		skills.put("c", List.of("c programming", "ansi c"));
		skills.put("c++", List.of("c++", "cpp"));
		skills.put("c#", List.of("c#", "c sharp"));
		skills.put(".net", List.of(".net", "dotnet", "asp.net", "asp net", ".net core"));
		skills.put("visual basic", List.of("visual basic", "vb.net", "vb6"));
		skills.put("cobol", List.of("cobol"));
		skills.put("fortran", List.of("fortran"));
		skills.put("mainframe", List.of("mainframe", "ibm mainframe", "z/os", "zos", "jcl"));
		skills.put("rpg", List.of("rpg", "as/400", "iseries"));
		skills.put("perl", List.of("perl"));
		skills.put("php", List.of("php", "laravel", "symfony", "codeigniter"));
		skills.put("ruby", List.of("ruby", "ruby on rails", "rails"));
		skills.put("go", List.of("golang", "go language"));
		skills.put("rust", List.of("rust"));
		skills.put("scala", List.of("scala"));
		skills.put("kotlin", List.of("kotlin"));
		skills.put("swift", List.of("swift", "ios development"));
		skills.put("objective-c", List.of("objective-c", "objective c"));
		skills.put("dart", List.of("dart", "flutter"));
		skills.put("android", List.of("android", "android development"));
		skills.put("vue.js", List.of("vue.js", "vuejs", "vue"));
		skills.put("svelte", List.of("svelte"));
		skills.put("next.js", List.of("next.js", "nextjs"));
		skills.put("jquery", List.of("jquery"));
		skills.put("bootstrap", List.of("bootstrap"));
		skills.put("tailwind css", List.of("tailwind", "tailwind css"));
		skills.put("sass", List.of("sass", "scss"));
		skills.put("graphql", List.of("graphql"));
		skills.put("soap", List.of("soap", "soap web services", "wsdl"));
		skills.put("oauth", List.of("oauth", "oauth2", "openid connect", "oidc", "jwt"));
		skills.put("tomcat", List.of("tomcat", "apache tomcat"));
		skills.put("weblogic", List.of("weblogic"));
		skills.put("websphere", List.of("websphere"));
		skills.put("nginx", List.of("nginx"));
		skills.put("apache", List.of("apache http server"));
		skills.put("sql server", List.of("sql server", "microsoft sql server", "t-sql", "tsql"));
		skills.put("db2", List.of("db2", "ibm db2"));
		skills.put("cassandra", List.of("cassandra"));
		skills.put("elasticsearch", List.of("elasticsearch", "elastic search", "elk"));
		skills.put("snowflake", List.of("snowflake"));
		skills.put("teradata", List.of("teradata"));
		skills.put("redshift", List.of("redshift", "amazon redshift"));
		skills.put("dynamodb", List.of("dynamodb", "dynamo db"));
		skills.put("firebase", List.of("firebase", "firestore"));
		skills.put("hadoop", List.of("hadoop", "hdfs", "mapreduce"));
		skills.put("spark", List.of("spark", "apache spark", "pyspark"));
		skills.put("hive", List.of("hive", "apache hive"));
		skills.put("airflow", List.of("airflow", "apache airflow"));
		skills.put("databricks", List.of("databricks"));
		skills.put("tableau", List.of("tableau"));
		skills.put("power bi", List.of("power bi", "powerbi"));
		skills.put("excel", List.of("excel", "microsoft excel", "vlookup", "pivot table"));
		skills.put("r", List.of("r programming", "r language"));
		skills.put("machine learning", List.of("machine learning", "ml"));
		skills.put("deep learning", List.of("deep learning"));
		skills.put("tensorflow", List.of("tensorflow"));
		skills.put("pytorch", List.of("pytorch", "torch"));
		skills.put("scikit-learn", List.of("scikit-learn", "sklearn"));
		skills.put("pandas", List.of("pandas"));
		skills.put("numpy", List.of("numpy"));
		skills.put("selenium", List.of("selenium"));
		skills.put("cypress", List.of("cypress"));
		skills.put("playwright", List.of("playwright"));
		skills.put("postman", List.of("postman"));
		skills.put("testng", List.of("testng"));
		skills.put("cucumber", List.of("cucumber", "bdd"));
		skills.put("jira", List.of("jira"));
		skills.put("confluence", List.of("confluence"));
		skills.put("terraform", List.of("terraform"));
		skills.put("ansible", List.of("ansible"));
		skills.put("chef", List.of("chef"));
		skills.put("puppet", List.of("puppet"));
		skills.put("helm", List.of("helm"));
		skills.put("openshift", List.of("openshift"));
		skills.put("prometheus", List.of("prometheus"));
		skills.put("grafana", List.of("grafana"));
		skills.put("splunk", List.of("splunk"));
		skills.put("datadog", List.of("datadog"));
		skills.put("salesforce", List.of("salesforce", "apex", "lightning web components", "lwc"));
		skills.put("servicenow", List.of("servicenow", "service now"));
		skills.put("sap", List.of("sap", "abap", "sap hana"));
		skills.put("pega", List.of("pega"));
		skills.put("mulesoft", List.of("mulesoft", "mule soft"));
		skills.put("uipath", List.of("uipath", "rpa"));
		skills.put("informatica", List.of("informatica"));
		skills.put("talend", List.of("talend"));
		skills.put("ssis", List.of("ssis"));
		skills.put("ssrs", List.of("ssrs"));
		skills.put("ssas", List.of("ssas"));
		skills.put("matlab", List.of("matlab"));
		skills.put("sas", List.of("sas"));

		return skills;
	}
}
