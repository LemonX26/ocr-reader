package com.primetals.ocr.image_data_extractor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExtractedData {
	private String fieldName; // Excel label name;
	private String rawTextByJess; // text returned by Tess4J
	private double confidence; // accuracy OCR level
}
