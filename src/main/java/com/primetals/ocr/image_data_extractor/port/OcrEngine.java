package com.primetals.ocr.image_data_extractor.port;

import java.awt.image.BufferedImage;

public interface OcrEngine {
	boolean supports(String engineName);
	String extractText(BufferedImage bufferedImage, String expectedDataType);
}
