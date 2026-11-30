package com.primetals.ocr.image_data_extractor.adapter;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PreprocessedTemplate {
	int width;
	int height; 
	double[] zeroMeanPixels;
}
