package com.primetals.ocr.image_data_extractor.adapter;

import java.awt.Point;
import java.awt.image.BufferedImage;

import javax.swing.text.TabableView;

import org.apache.poi.ss.formula.functions.Offset;
import org.springframework.stereotype.Component;

import com.primetals.ocr.image_data_extractor.model.RoiDefinition;
import com.primetals.ocr.image_data_extractor.port.ImageExtractor;

@Component
public class AwtImageExtractor implements ImageExtractor{

	public static final int SHAVE_MARGIN = 2;
	@Override
	public BufferedImage extractRegion(BufferedImage sourceImage , RoiDefinition roi, Point offSetPoint) {
		//// 1. Add the calculated anchor offset to the base coordinates of the cell from the XML and account for trimming
		int targetX = roi.getOffSetX() + (int) (offSetPoint.getX()) + SHAVE_MARGIN;
		int targetY = roi.getOffSetY() + (int) (offSetPoint.getY()) + SHAVE_MARGIN;
		int targetWidth = roi.getWidth() - (2 * SHAVE_MARGIN);
		int targetHeight = roi.getHeight() - (2 * SHAVE_MARGIN);	
		
		//// 2. Clamping to prevent going beyond the edge of the photo (RasterFormatException)
		targetX = Math.max(0,  Math.min(targetX, sourceImage.getWidth() - 1));
		targetY = Math.max(0,  Math.min(targetY, sourceImage.getHeight() - 1));
		targetWidth = Math.max(0,  Math.min(targetWidth, sourceImage.getWidth() - targetX));
		targetHeight = Math.max(0,  Math.min(targetHeight, sourceImage.getWidth() - targetY));

		return sourceImage.getSubimage(targetX, targetY, targetWidth, targetHeight);
	}

}
