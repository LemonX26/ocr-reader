package com.primetals.ocr.image_data_extractor.adapter;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.primetals.ocr.image_data_extractor.port.OcrEngine;

import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;

@Component
public class Tess4jOcrEngine implements OcrEngine{
	
	private final ITesseract tesseract;
	@Value("{dataPath}")
	private String dataPath;
	
	public Tess4jOcrEngine() {
		this.tesseract = new Tesseract();
		this.tesseract.setDatapath("tessdata");
		this.tesseract.setLanguage("eng"); //chinese possibly
		this.tesseract.setPageSegMode(7);
		this.tesseract.setVariable("debug_file", "nul");
	}

	@Override
	public boolean supports(String engineName) {
		return "TESS4J".equalsIgnoreCase(engineName);
	}

	@Override
	public String extractText(BufferedImage bufferedImage, String expectedDataType) {
		File tempfile = null;
		try {
			tempfile = File.createTempFile("ocr_temp", ".png");
			ImageIO.write(bufferedImage, "png", tempfile);
			
			String result = tesseract.doOCR(tempfile);
			result = cleanOcrText(result);
			return result != null ? result.trim() : "?";
		} catch (Exception e) {
			System.err.println("Error while OCR analyze extract: " + e.getMessage());
            return null;
		} finally {
			// Cleanup: Delete the temporary file after reading it so as not to clutter up the disk
			if(tempfile.exists() || tempfile == null) {
				tempfile.delete();
			}
		}
	}
	public String cleanOcrText(String ocrText) {
		String result = ocrText.replaceAll("[Oo]", "0")
				.replaceAll("[^0-9]", "")
				.trim();
		return result;
	}
	
	
}
