package com.primetals.ocr.image_data_extractor.adapter.filters;

import java.awt.image.BufferedImage;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import com.primetals.ocr.image_data_extractor.port.ImageFilter;
import net.sourceforge.tess4j.util.ImageHelper;

@Component
@Order(1)
public class GrayscaleFilter implements ImageFilter{

	@Override
	public BufferedImage apply(BufferedImage img) {
		if(img == null ) {
			System.err.println("Filtered image is null. ");
			return null;
		}
		BufferedImage grayscaleImg  = ImageHelper.convertImageToGrayscale(img);
		
		return grayscaleImg;
	}

}
