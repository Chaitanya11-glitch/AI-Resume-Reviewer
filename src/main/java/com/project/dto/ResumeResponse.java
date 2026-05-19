package com.project.dto;

import java.util.List;

public class ResumeResponse {
	
	private String atsScore;

    private String atsStatus;

	private boolean passesAtsWithoutChanges;

	private String decisionSummary;

	private String requiredExperience;

	private String candidateExperience;

	private boolean experienceMatch;

    private List<String> missingSkills;

	private List<String> skillsToAdd;

	private List<String> changesNeeded;

    private List<String> suggestions;

    private String overallAnalysis;
    
	public ResumeResponse() {
		super();
		// TODO Auto-generated constructor stub
	}

	public ResumeResponse(String atsScore, String atsStatus, boolean passesAtsWithoutChanges, String decisionSummary,
			String requiredExperience, String candidateExperience, boolean experienceMatch, List<String> missingSkills,
			List<String> skillsToAdd, List<String> changesNeeded, List<String> suggestions, String overallAnalysis) {
		super();
		this.atsScore = atsScore;
		this.atsStatus = atsStatus;
		this.passesAtsWithoutChanges = passesAtsWithoutChanges;
		this.decisionSummary = decisionSummary;
		this.requiredExperience = requiredExperience;
		this.candidateExperience = candidateExperience;
		this.experienceMatch = experienceMatch;
		this.missingSkills = missingSkills;
		this.skillsToAdd = skillsToAdd;
		this.changesNeeded = changesNeeded;
		this.suggestions = suggestions;
		this.overallAnalysis = overallAnalysis;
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

	public boolean isPassesAtsWithoutChanges() {
		return passesAtsWithoutChanges;
	}

	public void setPassesAtsWithoutChanges(boolean passesAtsWithoutChanges) {
		this.passesAtsWithoutChanges = passesAtsWithoutChanges;
	}

	public String getDecisionSummary() {
		return decisionSummary;
	}

	public void setDecisionSummary(String decisionSummary) {
		this.decisionSummary = decisionSummary;
	}

	public String getRequiredExperience() {
		return requiredExperience;
	}

	public void setRequiredExperience(String requiredExperience) {
		this.requiredExperience = requiredExperience;
	}

	public String getCandidateExperience() {
		return candidateExperience;
	}

	public void setCandidateExperience(String candidateExperience) {
		this.candidateExperience = candidateExperience;
	}

	public boolean isExperienceMatch() {
		return experienceMatch;
	}

	public void setExperienceMatch(boolean experienceMatch) {
		this.experienceMatch = experienceMatch;
	}

	public List<String> getMissingSkills() {
		return missingSkills;
	}

	public void setMissingSkills(List<String> missingSkills) {
		this.missingSkills = missingSkills;
	}

	public List<String> getSkillsToAdd() {
		return skillsToAdd;
	}

	public void setSkillsToAdd(List<String> skillsToAdd) {
		this.skillsToAdd = skillsToAdd;
	}

	public List<String> getChangesNeeded() {
		return changesNeeded;
	}

	public void setChangesNeeded(List<String> changesNeeded) {
		this.changesNeeded = changesNeeded;
	}

	public List<String> getSuggestions() {
		return suggestions;
	}

	public void setSuggestions(List<String> suggestions) {
		this.suggestions = suggestions;
	}

	public String getOverallAnalysis() {
		return overallAnalysis;
	}

	public void setOverallAnalysis(String overallAnalysis) {
		this.overallAnalysis = overallAnalysis;
	}

	@Override
	public String toString() {
		return "ResumeResponse [atsScore=" + atsScore + ", atsStatus=" + atsStatus + ", overallAnalysis="
				+ overallAnalysis + "]";
	}
    
    

}
