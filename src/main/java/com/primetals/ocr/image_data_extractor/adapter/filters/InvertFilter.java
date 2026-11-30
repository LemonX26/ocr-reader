package com.primetals.ocr.image_data_extractor.adapter.filters;

import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.primetals.ocr.image_data_extractor.port.ImageFilter;
@Component
@Order(4)
public class InvertFilter implements ImageFilter {

	@Override
	public BufferedImage apply(BufferedImage img) {
		RescaleOp rescaleOp = new RescaleOp(-2.0f, 255.0f, null);
		BufferedImage invertImg = rescaleOp.filter(img, null);
		return invertImg;
	}

}