/*package com.primetals.ocr.image_data_extractor.adapter;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.Serial;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.primetals.ocr.image_data_extractor.model.AnchorConfig;
import com.primetals.ocr.image_data_extractor.port.ImageAlignmentStrategy;

import net.sourceforge.tess4j.util.ImageHelper;

@Component
public class TemplateMatchingAlignment implements ImageAlignmentStrategy {
	private static final int SAMPLING_STEP = 2;
	private static final int DEFAULT_SEARCH_RADIUS = 200; 	

	private final Path anchorsBaseDir;

    public TemplateMatchingAlignment(
            @Value("${ocr.paths.anchors-dir:./files/in/anchors}") String anchorsDirPath) {
        this.anchorsBaseDir = Path.of(anchorsDirPath).toAbsolutePath().normalize();
    }
	@Override
	public Point findAnchorPosition(BufferedImage sourceImage, AnchorConfig anchorConfig) {
		Path patternPath = anchorConfig.resolveSecurePath(anchorsBaseDir);
		if (!Files.isRegularFile(patternPath)) {
            throw new IllegalStateException("Anchor template file does not exist: " + patternPath);
        }
		try {			
			//// 1. Load a small anchor image assigned to this specific block
			if(patternPath == null) {
				System.err.println("Warning anchor file is miising or null " + anchorConfig.getPatternPath());
				return new Point(0,0);
			}
			BufferedImage pattern = ImageIO.read(patternPath.toFile());
			
			int expectedX = anchorConfig.getExpectedX();
			int expectedY = anchorConfig.getExpectedY();
			
			int searchRadius = anchorConfig.getRadius() > 0 ? anchorConfig.getRadius() : DEFAULT_SEARCH_RADIUS;
			
			BufferedImage grayImage = ImageHelper.convertImageToGrayscale(sourceImage);
			BufferedImage grayPattern = ImageHelper.convertImageToGrayscale(pattern);
			
			Point bestMatch = findBestMatchSAD(grayImage, grayPattern, expectedX, expectedY, searchRadius);
		
			System.out.printf("[ALIGNMENT] Pattern '%s' matched at: (%d, %d) | Expected: (%d, %d)%n",
                    anchorConfig.getPatternPath(), bestMatch.x, bestMatch.y, expectedX, expectedY);
			return bestMatch;
            // ZMIANA: Zamiast kopiować i przesuwać całe zdjęcie, zwracamy sam wektor przesunięcia!
			//return new Point(anchorConfig.getExpectedX(), anchorConfig.getExpectedY()); //bestX, bestY
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read anchor file: " + patternPath, e);
        }
		
	}

	/*
	 * SAD - Sum of Absolute Differences It is much faster to compute on a black-and-white (grayscale) image than on a color image for one main reason:
	 * the number of data channels that need to be processed. 
	 * Black-and-white(grayscale): Each pixel is described by only one value (representing brightness, typically from 0 to 255). 
	 * Color image (e.g., RGB): Each pixel is described by three values (red, green, blue) 256^3 possibilities.
	 
	public Point findBestMatchSAD(BufferedImage grayImage, BufferedImage grayPattern, int expectedX, int expectedY, int searchRadius) {
		long minDifference = Long.MAX_VALUE;
		int bestX = 0;
		int bestY = 0;
		
		// We define the search “window” (Bounding Box)
        // Math.max and Math.min prevent us from going outside the image array
		int startX = Math.max(0, expectedX - DEFAULT_SEARCH_RADIUS);
		int endX = Math.min(grayImage.getWidth() - grayPattern.getWidth(), expectedX + searchRadius);
		
		int startY = Math.max(0, expectedY - DEFAULT_SEARCH_RADIUS);
		int endY = Math.min(grayImage.getHeight() - grayPattern.getHeight(), expectedY + searchRadius);

		for (int y = startY; y < endY; y += SAMPLING_STEP) {
			for (int x = startX; x < endX; x += SAMPLING_STEP) {
				long currentDifference = 0;

				for (int patternY = 0; patternY < grayPattern.getHeight(); patternY++) {
					for (int patternX = 0; patternX < grayPattern.getWidth(); patternX++) {

						int luminationFromRawImage = grayImage.getRGB(x + patternX, y + patternY) & 0xFF;
                        int luminationFromPattern = grayPattern.getRGB(patternX, patternY) & 0xFF;

						currentDifference += Math.abs(luminationFromPattern - luminationFromRawImage);

						if (currentDifference >= minDifference)
							break;
					}
					if (currentDifference >= minDifference)
						break;
				}
				if (currentDifference < minDifference) {
					minDifference = currentDifference;
					bestX = x;
					bestY = y;
				}
			}
		}
		return new Point(bestX, bestY);

	}

}
*/
