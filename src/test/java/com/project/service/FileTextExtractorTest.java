package com.project.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class FileTextExtractorTest {

	private final FileTextExtractor extractor = new FileTextExtractor();

	@Test
	void extractsTextResumeUpload() {
		MockMultipartFile file = new MockMultipartFile(
				"resumeFile",
				"resume.txt",
				"text/plain",
				"Java developer with Spring Boot REST APIs MySQL Docker AWS".getBytes());

		String text = extractor.extractResumeText(file);

		assertEquals("Java developer with Spring Boot REST APIs MySQL Docker AWS", text);
	}

	@Test
	void rejectsUnsupportedFileType() {
		MockMultipartFile file = new MockMultipartFile(
				"resumeFile",
				"resume.png",
				"image/png",
				"not a resume".getBytes());

		assertThrows(IllegalArgumentException.class, () -> extractor.extractResumeText(file));
	}
}
