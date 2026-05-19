package com.project.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileTextExtractor {

	private static final int MINIMUM_RESUME_TEXT_LENGTH = 20;
	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx", "txt");

	private final Tika tika = new Tika();

	public String extractResumeText(MultipartFile file) {
		validateFile(file);

		try (InputStream inputStream = file.getInputStream()) {
			String extractedText = tika.parseToString(inputStream).trim();
			if (extractedText.length() < MINIMUM_RESUME_TEXT_LENGTH) {
				throw new IllegalArgumentException("Could not extract enough resume text from the uploaded file.");
			}

			return extractedText;
		} catch (IOException | TikaException e) {
			throw new IllegalArgumentException("Could not read resume file. Upload a valid PDF, Word, or TXT file.");
		}
	}

	private void validateFile(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Resume file is required.");
		}

		String extension = getExtension(file.getOriginalFilename());
		if (!ALLOWED_EXTENSIONS.contains(extension)) {
			throw new IllegalArgumentException("Unsupported resume file type. Upload PDF, DOC, DOCX, or TXT.");
		}
	}

	private String getExtension(String filename) {
		if (!StringUtils.hasText(filename) || !filename.contains(".")) {
			return "";
		}

		return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
	}
}
