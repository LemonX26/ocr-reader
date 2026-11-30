package com.primetals.ocr.image_data_extractor.adapter.filters;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import com.primetals.ocr.image_data_extractor.port.ImageFilter;

@Component
@Order(2)
public class MedianFilterAdapter implements ImageFilter{

	@Override
	public BufferedImage apply(BufferedImage img) {
		int[] R = new int[9];
		int[] G = new int[9];
		int[] B = new int[9];
		BufferedImage output = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
		
		for (int y = 1; y < img.getHeight() - 1; y++) {
			for (int x = 1; x < img.getWidth() - 1; x++) {
				
				int k = 0;
				
				for (int dy = -1; dy <= 1; dy++) {
					for (int dx = -1; dx <= 1; dx++) {
						int rgb = img.getRGB(x + dx, y + dy);

						// Extract the R, G, and B values using bitwise operations
						 // and immediately store them in the appropriate ‘k’ positions in our small arrays.
						R[k] = (rgb >> 16) & 0xFF;
						G[k] = (rgb >> 8) & 0xFF;
						B[k] = rgb & 0xFF;
						k++;
					}
				}
				Arrays.sort(R);
				Arrays.sort(G);
				Arrays.sort(B);

				// We create a new color (the median is at index 4)
				int newRgb = (R[4] << 16) | (G[4] << 8) | B[4];
				
				output.setRGB(x, y, newRgb);
			}
		}
		
		return output;
	}

}
