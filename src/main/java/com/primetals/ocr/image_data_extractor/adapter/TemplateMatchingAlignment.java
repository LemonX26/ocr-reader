package com.primetals.ocr.image_data_extractor.adapter;

import com.primetals.ocr.image_data_extractor.model.AnchorConfig;
import com.primetals.ocr.image_data_extractor.port.ImageAlignmentStrategy;

import lombok.experimental.var;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TemplateMatchingAlignment implements ImageAlignmentStrategy {

    private final Path anchorsBaseDir;
    private static final float MIN_ZNCC_CONFIDENCE = 0.7f;
    private final Map<Path, PreprocessedTemplate> templateCache = new ConcurrentHashMap<>();

    public TemplateMatchingAlignment(
            @Value("${ocr.paths.anchors-dir:./files/in/anchors}") String anchorsDirPath) {
        this.anchorsBaseDir = Path.of(anchorsDirPath).toAbsolutePath().normalize();
    }

  
    @Override
    public Point findAnchorPosition(BufferedImage sourceImage, AnchorConfig anchorConfig) {
        Path patternPath = anchorConfig.resolveSecurePath(anchorsBaseDir);
        PreprocessedTemplate tpl = templateCache.computeIfAbsent(patternPath, this::loadAndPreprocessTemplate);

        int radius = anchorConfig.getRadius();
        int expX = anchorConfig.getExpectedX();
        int expY = anchorConfig.getExpectedY();

        // Clamp search bounding box to source image boundaries
        int minX = Math.max(0, expX - radius);
        int minY = Math.max(0, expY - radius);
        int maxX = Math.min(sourceImage.getWidth() - tpl.getWidth(), expX + radius);
        int maxY = Math.min(sourceImage.getHeight() - tpl.getHeight(), expY + radius);

        if (maxX <= minX || maxY <= minY) {
            throw new IllegalStateException("Search bounding box is outside image bounds for pattern: " + patternPath);
        }

        // Extract search region once into a flat 1D grayscale array for fast L1/L2 cache access
        int roiWidth = (maxX - minX) + tpl.getWidth();
        int roiHeight = (maxY - minY) + tpl.getHeight();
        int[] searchRoiLuma = extractLuminanceArray(sourceImage, minX, minY, roiWidth, roiHeight);

        // Stage 1: Coarse search (step = 4px, template pixel stride = 2)
        int coarseBestX = expX;
        int coarseBestY = expY;
        double bestScore = -Double.MAX_VALUE;

        for (int y = minY; y <= maxY; y += 4) {
            int localY = y - minY;
            for (int x = minX; x <= maxX; x += 4) {
                int localX = x - minX;
                double score = computeZncc(searchRoiLuma, roiWidth, localX, localY, tpl, 2);
                if (score > bestScore) {
                    bestScore = score;
                    coarseBestX = x;
                    coarseBestY = y;
                }
            }
        }

        // Stage 2: Fine search around coarse winner (+/- 4px window, step = 1px, stride = 1)
        int fineMinX = Math.max(minX, coarseBestX - 4);
        int fineMaxX = Math.min(maxX, coarseBestX + 4);
        int fineMinY = Math.max(minY, coarseBestY - 4);
        int fineMaxY = Math.min(maxY, coarseBestY + 4);

        int finalBestX = coarseBestX;
        int finalBestY = coarseBestY;
        bestScore = -Double.MAX_VALUE;

        for (int y = fineMinY; y <= fineMaxY; y++) {
            int localY = y - minY;
            for (int x = fineMinX; x <= fineMaxX; x++) {
                int localX = x - minX;
                double score = computeZncc(searchRoiLuma, roiWidth, localX, localY, tpl, 1);
                if (score > bestScore) {
                    bestScore = score;
                    finalBestX = x;
                    finalBestY = y;
                }
            }
        }

        System.out.printf("Anchor [%s] matched at (%d, %d) with ZNCC score: %.4f%n",
                patternPath.getFileName(), finalBestX, finalBestY, bestScore);

        return new Point(finalBestX, finalBestY);
    }

    /**
	 * Computes Zero-Mean Normalized Cross-Correlation (ZNCC) between a candidate window
	 * in the source ROI and the preprocessed template. Invariant to global brightness
	 * and contrast shifts.
	 *
	 * <pre>
	 *                    sum( (I(x,y) - meanI) * (T(x,y) - meanT) )
	 * ZNCC(u, v) = --------------------------------------------------------
	 *               sqrt( sum((I(x,y) - meanI)^2) * sum((T(x,y) - meanT)^2) )
	 * </pre>
	 *
	 * Where:
	 * <ul>
	 *   <li>{@code I(x,y)} - pixel luminance in the source ROI window starting at {@code (startX, startY)}</li>
	 *   <li>{@code meanI} - mean luminance of the candidate window</li>
	 *   <li>{@code T(x,y) - meanT} - precomputed zero-mean template value ({@code tplZeroMean})</li>
	 *   <li>Output range: {@code [-1.0, 1.0]}, where {@code 1.0} is an exact match and {@code -1.0} is returned for flat regions</li>
	 * </ul>
	 */  
    private double computeZncc(int[] roiLumination, int roiStride, int startX, int startY,
    		PreprocessedTemplate preprocessedTemplate, int pixelStride) {

        double[] tplZeroMean = preprocessedTemplate.getZeroMeanPixels();

        // 1. Compute local mean of candidate window in source image
        long sumI = 0;
        int count = 0;
        for (int ty = 0; ty < preprocessedTemplate.getHeight(); ty += pixelStride) {
            int roiRowOffset = (startY + ty) * roiStride + startX;
            for (int tx = 0; tx < preprocessedTemplate.getWidth(); tx += pixelStride) {
                sumI += roiLumination[roiRowOffset + tx];
                count++;
            }
        }
        double meanI = (double) sumI / count;

        // 2. Compute cross-correlation numerator and source window variance
        double numerator = 0.0;
        double varianceI = 0.0;
        double varianceT = 0.0;

        for (int ty = 0; ty < preprocessedTemplate.height; ty += pixelStride) {
            int roiRowOffset = (startY + ty) * roiStride + startX;
            int templateRowOffset = ty * preprocessedTemplate.width;
            for (int tx = 0; tx < preprocessedTemplate.width; tx += pixelStride) {
                double diffI = roiLumination[roiRowOffset + tx] - meanI;
                double diffT = tplZeroMean[templateRowOffset + tx];

                numerator += diffI * diffT;
                varianceI += diffI * diffI;
                varianceT += diffT * diffT;
            }
        }

        double denominator = Math.sqrt(varianceI * varianceT);
        return (denominator < 1e-5) ? -1.0 : (numerator / denominator);
    }

    private PreprocessedTemplate loadAndPreprocessTemplate(Path path) {
        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Anchor template file does not exist: " + path);
        }
        try {
            BufferedImage img = ImageIO.read(path.toFile());
            if (img == null) {
                throw new IllegalStateException("Unsupported image format for anchor: " + path);
            }      
            int[] lumination = extractLuminanceArray(img, 0, 0, img.getWidth(), img.getHeight());

            long sum = 0;
            for (int val : lumination) {
                sum += val;
            }
            double mean = (double) sum / lumination.length;

            double[] zeroMean = new double[lumination.length];
            for (int i = 0; i < lumination.length; i++) {
                zeroMean[i] = lumination[i] - mean;
            }

            return new PreprocessedTemplate(img.getWidth(), img.getHeight(), zeroMean);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read anchor template: " + path, e);
        }
    }

    private int[] extractLuminanceArray(BufferedImage img, int startX, int startY, int width, int height) {
        int[] argb = img.getRGB(startX, startY, width, height, null, 0, width);
        int[] lumination = new int[argb.length];
        for (int i = 0; i < argb.length; i++) {
            int pixel = argb[i];
            int r = (pixel >> 16) & 0xFF;
            int g = (pixel >> 8) & 0xFF;
            int b = pixel & 0xFF;
            // Fast integer luminance approximation: Y = (2*R + 5*G + B) / 8
            lumination[i] = (2 * r +  5 * g + b) >> 3;
        }
        return lumination;
    }

}