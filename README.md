# AI Resume Reviewer

AI Resume Reviewer is a Spring Boot REST API that compares a candidate resume with a job description and returns an ATS-style review powered by Gemini AI. It stores each analysis in MySQL so users can track previous resume reviews.

## Features

- Resume-to-job-description analysis using Gemini AI
- ATS score and PASS/FAIL recommendation
- Missing skills and improvement suggestions
- Review history stored with Spring Data JPA
- Request validation for cleaner API errors
- Environment-based configuration for secrets and database credentials

## Tech Stack

- Java 21
- Spring Boot
- Spring Web MVC
- Spring Data JPA
- MySQL
- Gemini API
- Maven

## API Endpoints

Base path:

```text
/AI-Resume-Reviewer
```

Analyze a resume:

```http
POST /AI-Resume-Reviewer/analyze
Content-Type: application/json
```

```json
{
  "resume": "Paste resume text here...",
  "jobDescription": "Paste job description text here..."
}
```

Example response:

```json
{
  "atsScore": "86%",
  "atsStatus": "PASS",
  "missingSkills": ["AWS", "Docker"],
  "suggestions": ["Add measurable cloud deployment achievements"],
  "overallAnalysis": "Strong backend match with room to improve DevOps keywords."
}
```

View saved reviews:

```http
GET /AI-Resume-Reviewer/history
```

## Local Setup

1. Install Java 21 and MySQL.
2. Create a MySQL database:

```sql
CREATE DATABASE AI_Project;
```

3. Set environment variables. Use `.env.example` as a guide:

```text
GEMINI_API_KEY=your-api-key
DB_URL=jdbc:mysql://localhost:3306/AI_Project
DB_USERNAME=root
DB_PASSWORD=your-password
```

4. Run the app:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

## Tests

```bash
./mvnw test
```

On Windows PowerShell:

```powershell
.\mvnw.cmd test
```

## Resume Bullet

Built an AI-powered resume review REST API using Java, Spring Boot, MySQL, and Gemini AI that analyzes resumes against job descriptions, generates ATS scores, identifies missing skills, recommends improvements, and persists review history with Spring Data JPA.

## GitHub Notes

Before pushing this project, make sure no real API keys are committed. This project now reads `GEMINI_API_KEY`, database URL, username, and password from environment variables.
