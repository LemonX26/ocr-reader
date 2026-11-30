package com.primetals.ocr.image_data_extractor.port;

import java.awt.Point;
import java.awt.image.BufferedImage;

import org.apache.poi.ss.formula.functions.Offset;

import com.primetals.ocr.image_data_extractor.model.RoiDefinition;

public interface ImageExtractor {
	default BufferedImage extractRegion(BufferedImage srcImage, RoiDefinition roi) {
		return extractRegion(srcImage, roi,new Point(0,0));
	}
	// Wycina mały prostokąt z dużego zdjęcia na podstawie definicji ROI
	BufferedImage extractRegion(BufferedImage bufferedImage, RoiDefinition roi, Point point);
}
