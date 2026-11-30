package com.primetals.ocr.image_data_extractor.adapter.filters;

import java.awt.image.BufferedImage;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.primetals.ocr.image_data_extractor.port.ImageFilter;

@Component
@Order(3)
public class BinaryFilter implements ImageFilter {

	// Minimum brightness difference between the background and the text.
    // Prevents noise from being generated when the segment is actually empty (no digit).
    private static final int MIN_CONTRAST_SPAN = 35;
    private static final float OPTIMAL_PERCENTAGE_DYNAMIC_THRESHOLD = 0.55f; 

    @Override
    public BufferedImage apply(BufferedImage img) {
    	BufferedImage output = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
    	
    	int minLumination = 255;
    	int maxLumination = 0;
    	
    	//STEP 1: Find the most brightness and darkness pixel in current fragment.
    	for (int y = 2; y < img.getHeight() - 2; y++) {
			for (int x = 2; x < img.getWidth() - 2; x++) {
				int rgb = img.getRGB(x, y);
				int r = (rgb >> 16) & 0xFF;
				int g = (rgb >> 8) & 0xFF;
				int b = (rgb) & 0xFF;
				
				int lumination = Math.max(r, Math.max(g, b));
				
				if(lumination < minLumination) minLumination = lumination;
				if(lumination > maxLumination) maxLumination = lumination;
			}
		}
    	// If the segment contains only a uniform background (an empty table cell), return pure black
    	if((maxLumination - minLumination) < MIN_CONTRAST_SPAN) {
    		return output;
    	}
    	
    	// STEP 2: Calculate the dynamic threshold exactly at the 55% point between the background and the brightest point of the digit
    	int dynamicThreshold = minLumination + (int) ((maxLumination - minLumination) * OPTIMAL_PERCENTAGE_DYNAMIC_THRESHOLD);
    	
    	// STEP 3: Convert the image to binary and, at the same time, 
    	//clear the 2-pixel margin (this removes the border on the right side!)
    	for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				if(x < 2 || x >= img.getWidth() - 2 || y < 2 || y >= img.getHeight() - 2) {
					output.setRGB(x, y, 0x000000); //black
					continue;
				}
				int rgb = img.getRGB(x, y);
				
				int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int lumination = Math.max(r, Math.max(g, b));
				
                if(lumination >= dynamicThreshold) {
                	output.setRGB(x, y, 0xFFFFFF);	// CLEAR WHITE  (Digit)
                }else{
                	output.setRGB(x, y, 0x000000); //CLEAR DARK (Background)
                }
			}
		}
    	
    	return output;
    }
    
}