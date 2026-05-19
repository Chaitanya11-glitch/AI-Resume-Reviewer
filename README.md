# AI Resume Reviewer

AI Resume Reviewer is a Spring Boot REST API that compares a candidate resume with a job description and returns an ATS-style review powered by Gemini AI. It stores each analysis in MySQL so users can track previous resume reviews.

## Features

- Resume-to-job-description analysis using Gemini AI
- ATS score and PASS/FAIL recommendation
- Clear decision on whether the resume can pass ATS without changes
- Missing skills and improvement suggestions
- Skills to add and resume changes needed when the resume does not pass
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
  "passesAtsWithoutChanges": true,
  "decisionSummary": "The resume should pass ATS for this role.",
  "missingSkills": ["AWS", "Docker"],
  "skillsToAdd": ["AWS", "Docker"],
  "changesNeeded": ["Add cloud deployment details to recent project bullets"],
  "suggestions": ["Add measurable cloud deployment achievements"],
  "overallAnalysis": "Strong backend match with room to improve DevOps keywords."
}
```

Analyze an uploaded resume file:

```http
POST /AI-Resume-Reviewer/analyze-file
Content-Type: multipart/form-data
```

Form-data fields:

```text
resumeFile: PDF, DOC, DOCX, or TXT file
jobDescription: Paste job description text here
```

In Postman, choose **Body > form-data**. Set `resumeFile` type to **File** and `jobDescription` type to **Text**.

Analyze pasted text without JSON:

```http
POST /AI-Resume-Reviewer/analyze-text
Content-Type: application/x-www-form-urlencoded
```

In Postman, choose **Body > x-www-form-urlencoded** and add:

```text
resume: Paste resume text here
jobDescription: Paste job description text here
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

For Windows cmd, set them for the current terminal:

```cmd
set GEMINI_API_KEY=your-api-key
set DB_URL=jdbc:mysql://localhost:3306/AI_Project?createDatabaseIfNotExist=true^&useSSL=false^&allowPublicKeyRetrieval=true^&serverTimezone=UTC
set DB_USERNAME=root
set DB_PASSWORD=your-mysql-password
```

Or save them permanently:

```cmd
setx GEMINI_API_KEY "your-api-key"
setx DB_URL "jdbc:mysql://localhost:3306/AI_Project?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
setx DB_USERNAME "root"
setx DB_PASSWORD "your-mysql-password"
```

After using `setx`, close and reopen cmd.

You can also copy `src/main/resources/application-local.properties.example` to `src/main/resources/application-local.properties`, fill in your values, and run the app with the `local` profile. The real local file is ignored by Git.

4. Run the app:

```bash
./mvnw spring-boot:run
```

On Windows cmd:

```cmd
mvnw.cmd spring-boot:run
```

With the local profile:

```cmd
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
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
