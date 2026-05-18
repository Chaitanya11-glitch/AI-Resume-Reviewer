package com.project.dto;

import java.util.List;

public class ResumeResponse {
	
	private String atsScore;

    private String atsStatus;

    private List<String> missingSkills;

    private List<String> suggestions;

    private String overallAnalysis;
    
	public ResumeResponse() {
		super();
		// TODO Auto-generated constructor stub
	}

	public ResumeResponse(String atsScore, String atsStatus, List<String> missingSkills, List<String> suggestions,
			String overallAnalysis) {
		super();
		this.atsScore = atsScore;
		this.atsStatus = atsStatus;
		this.missingSkills = missingSkills;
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

	public List<String> getMissingSkills() {
		return missingSkills;
	}

	public void setMissingSkills(List<String> missingSkills) {
		this.missingSkills = missingSkills;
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
