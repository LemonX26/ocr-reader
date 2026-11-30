package com.primetals.ocr.image_data_extractor.port;

import java.awt.image.BufferedImage;
import java.util.List;

public interface ImageFilter {
	//List<ImageFilter> filters;
	BufferedImage apply(BufferedImage img); 
}
