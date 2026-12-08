package org.efrenjm.investingtracker;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureDependencyTest {
	private static final Path BASE_SRC = Path.of("src/main/java/org/efrenjm/investingtracker");

	@Test
	void domainHasNoFrameworkOrReactiveImports() throws IOException {
		List<String> violations = findImportViolations(
				BASE_SRC.resolve("domain"),
				List.of("org.springframework.", "org.bson.", "jakarta.", "com.fasterxml.", "reactor.")
		);
		assertTrue(violations.isEmpty(), "Domain layer dependency violations:\n" + String.join("\n", violations));
	}

	@Test
	void applicationHasNoSpringBsonOrJakartaImports() throws IOException {
		List<String> violations = findImportViolations(
				BASE_SRC.resolve("application"),
				List.of("org.springframework.", "org.bson.", "jakarta.")
		);
		assertTrue(violations.isEmpty(), "Application layer dependency violations:\n" + String.join("\n", violations));
	}

	@Test
	void interfacesDoesNotImportPersistenceAdapters() throws IOException {
		List<String> violations = findImportViolations(
				BASE_SRC.resolve("interfaces"),
				List.of("org.efrenjm.investingtracker.infrastructure.persistence.", "org.bson.")
		);
		assertTrue(violations.isEmpty(), "Interfaces layer dependency violations:\n" + String.join("\n", violations));
	}

	private List<String> findImportViolations(Path root, List<String> forbiddenPrefixes) throws IOException {
		List<String> violations = new ArrayList<>();
		if (!Files.exists(root)) {
			return violations;
		}
		try (Stream<Path> paths = Files.walk(root)) {
			List<Path> javaFiles = paths.filter(p -> p.toString().endsWith(".java")).toList();
			for (Path file : javaFiles) {
				List<String> lines = Files.readAllLines(file);
				for (int i = 0; i < lines.size(); i++) {
					String line = lines.get(i).trim();
					if (line.startsWith("import ")) {
						for (String prefix : forbiddenPrefixes) {
							if (line.contains(prefix)) {
								violations.add(file + ":" + (i + 1) + " -> " + line);
							}
						}
					}
				}
			}
		}
		return violations;
	}
}
