package com.primetals.ocr.image_data_extractor.model;

import java.nio.file.Path;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@Setter
@NoArgsConstructor
public class AnchorConfig {
	@JacksonXmlProperty(isAttribute = true, localName = "pattern")
    private String patternPath; // Path to pattern file
    
    @JacksonXmlProperty(isAttribute = true, localName = "positionX")
    private int expectedX; // Position X in reference pattern photo
    
    @JacksonXmlProperty(isAttribute = true, localName = "positionY")
    private int expectedY; // Position Y in reference pattern photo
    
    @JacksonXmlProperty(isAttribute = true, localName = "radius")
    private int radius; // Range of Bounding Box
    
    public Path resolveSecurePath(Path baseDir) {
        if (patternPath == null || patternPath.isBlank()) {
            throw new IllegalArgumentException("Pattern attribute in <anchor> tag cannot be null or empty");
        }
        Path normalizedBase = baseDir.toAbsolutePath().normalize();
        Path resolved = normalizedBase.resolve(patternPath.trim()).normalize();
        if (!resolved.startsWith(normalizedBase)) {
            throw new SecurityException("Path traversal attempt detected: " + patternPath);
        }
        return resolved;
    }
}
