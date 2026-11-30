package com.primetals.ocr.image_data_extractor.service;

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;
import javax.imageio.ImageIO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.primetals.ocr.image_data_extractor.adapter.JacksonXmlConfigParser;
import com.primetals.ocr.image_data_extractor.adapter.PerspectiveRectifierAdapter;
import com.primetals.ocr.image_data_extractor.adapter.PerspectiveRectifierAdapter.Point2D;
import com.primetals.ocr.image_data_extractor.adapter.PerspectiveRectifierAdapter.QuadPoints;
import com.primetals.ocr.image_data_extractor.model.AnchorConfig;
import com.primetals.ocr.image_data_extractor.model.GridColumn;
import com.primetals.ocr.image_data_extractor.model.PerspectiveConfig;
import com.primetals.ocr.image_data_extractor.model.RoiDefinition;
import com.primetals.ocr.image_data_extractor.model.RoiGridConfig;
import com.primetals.ocr.image_data_extractor.model.XmlConfiguration;
import com.primetals.ocr.image_data_extractor.port.ImageAlignmentStrategy;
import com.primetals.ocr.image_data_extractor.port.ImageExtractor;
import com.primetals.ocr.image_data_extractor.port.ImageFilter;
import com.primetals.ocr.image_data_extractor.port.OcrEngine;

@Service
public class ImageProccessingService {

    private final Path sourceImagePath;
    private final Path preprocessedDir;
    private final boolean savePreprocessed;
    private final PerspectiveRectifierAdapter perspectiveRectifier;
    private final ImageAlignmentStrategy alignmentStrategy;
    private final List<OcrEngine> ocrEngines;
    private final JacksonXmlConfigParser xmlParser;
    private final ImageExtractor imageExtractor;
    private final List<ImageFilter> imageFilters;

    public ImageProccessingService(
            @Value("${ocr.paths.source-image:./files/in/IMG_5254.jpg}") String sourceImagePathString,
            @Value("${ocr.paths.preprocessed-dir:./files/out/debug_preprocessed}") String preprocessedDirString,
            @Value("${ocr.debug.save-preprocessed:false}") boolean savePreprocessed,
            PerspectiveRectifierAdapter perspectiveRectifier,
            ImageAlignmentStrategy alignmentStrategy,
            List<OcrEngine> ocrEngines,
            JacksonXmlConfigParser xmlParser,
            ImageExtractor imageExtractor,
            List<ImageFilter> imageFilters) {
        this.sourceImagePath = Path.of(sourceImagePathString).toAbsolutePath().normalize();
        this.preprocessedDir = Path.of(preprocessedDirString).toAbsolutePath().normalize();
        this.savePreprocessed = savePreprocessed;
        this.perspectiveRectifier = perspectiveRectifier;
        this.alignmentStrategy = alignmentStrategy;
        this.ocrEngines = ocrEngines;
        this.xmlParser = xmlParser;
        this.imageExtractor = imageExtractor;
        this.imageFilters = imageFilters;
        System.out.println("[INIT] ImageProccessingService | savePreprocessed=" + savePreprocessed
                + " | preprocessedDir=" + this.preprocessedDir);
    }

    public void processImage(String xmlPath, String pathToOutputDir) throws IOException {
        Path normalizedXmlPath = Path.of(xmlPath).toAbsolutePath().normalize();
        Path normalizedOutputDir = Path.of(pathToOutputDir).toAbsolutePath().normalize();

        if (!Files.exists(sourceImagePath) || !Files.isRegularFile(normalizedXmlPath)) {
            System.err.println("[ERROR] Graphic or XML file was not found: " + sourceImagePath);
            return;
        }

        try {
            Files.createDirectories(normalizedOutputDir);
            
            System.out.println("STEP 1: Loading configuration XML...");
            XmlConfiguration config = xmlParser.parse(normalizedXmlPath.toString());

            System.out.println("STEP 2: Loading photo...");
            BufferedImage rawImage = ImageIO.read(sourceImagePath.toFile());
            if (rawImage == null) {
                throw new IllegalStateException("Failed to decode source image: " + sourceImagePath);
            }

            BufferedImage workingImage = rawImage;
            PerspectiveConfig perspectiveCfg = config.getPerspectiveConfig();
            if (perspectiveCfg != null) {
                System.out.println("STEP 2.5: Detecting 4 corner anchors and rectifying perspective...");
                QuadPoints detectedQuad = detectCornerQuad(rawImage, perspectiveCfg);
                workingImage = rectifyAndSavePreview(
                        rawImage,
                        detectedQuad,
                        perspectiveCfg.getTargetWidth(),
                        perspectiveCfg.getTargetHeight(),
                        perspectiveCfg.getMargin()
                );
            }

            if (config.getGrids() == null || config.getGrids().isEmpty()) {
                System.out.println("No <roiGrid> configured. Perspective rectification test finished.");
                return;
            }

            OcrEngine ocrEngine = ocrEngines.stream()
                    .filter(e -> e.supports("TESS4J"))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Could not find OCR engine"));

            System.out.println("STEP 3: OCR Analyzing and cutting");
            int debugCounter = 0;
            Point zeroOffset = new Point(0, 0);

            for (RoiGridConfig grid : config.getGrids()) {
                AnchorConfig localAnchor = grid.getAnchorConfig();
                if (localAnchor == null) {
                    throw new IllegalStateException("Missing <anchor> configuration for grid: " + grid.getGridName());
                }

                Point foundAnchor = alignmentStrategy.findAnchorPosition(workingImage, localAnchor);

                int gridStartX = foundAnchor.x + grid.getRelativeStartX();
                int gridStartY = foundAnchor.y + grid.getRelativeStartY();

                for (int row = 0; row < grid.getMaxRows(); row++) {
                    int currentY = gridStartY + (row * grid.getYSpacing());

                    for (int col = 0; col < grid.getColumns().size(); col++) {
                        int currentX = gridStartX + (col * grid.getXSpacing());
                        GridColumn gridColumn = grid.getColumns().get(col);

                        String fieldName = gridColumn.getName().trim() + "_" + grid.getGridName() + "_" + row;
                        RoiDefinition dynamicRoi = new RoiDefinition(
                                fieldName,
                                currentX,
                                currentY,
                                grid.getCellWidth(),
                                grid.getCellHeight(),
                                "NUMERIC"
                        );

                        BufferedImage fragment = imageExtractor.extractRegion(workingImage, dynamicRoi, zeroOffset);

                        for (ImageFilter imageFilter : imageFilters) {
                            fragment = imageFilter.apply(fragment);
                        }

                        String text = ocrEngine.extractText(fragment, dynamicRoi.getExpectedDataType());
                        System.out.println("Excerpt " + (debugCounter++) + " [" + dynamicRoi.getFieldName() + "] Read: " + text);
                    }
                }
            }
            System.out.println("Test finished!");

        } catch (Exception e) {
            System.err.println("Error [" + e.getClass().getSimpleName() + "]: " + e.getMessage());
            e.printStackTrace(System.err);
        }
    }

    private QuadPoints detectCornerQuad(BufferedImage rawImage, PerspectiveConfig perspectiveConfig) {
        System.out.printf("[CONFIG] BL expected=(%d, %d), pattern=%s, radius=%d%n",
                perspectiveConfig.getBottomLeft().getExpectedX(),
                perspectiveConfig.getBottomLeft().getExpectedY(),
                perspectiveConfig.getBottomLeft().getPatternPath(),
                perspectiveConfig.getBottomLeft().getRadius());

        Point topLeft = alignmentStrategy.findAnchorPosition(rawImage, perspectiveConfig.getTopLeft());
        Point topRight = alignmentStrategy.findAnchorPosition(rawImage, perspectiveConfig.getTopRight());
        Point bottomRight = alignmentStrategy.findAnchorPosition(rawImage, perspectiveConfig.getBottomRight());
        Point bottomLeft = alignmentStrategy.findAnchorPosition(rawImage, perspectiveConfig.getBottomLeft());

        return new QuadPoints(
                new Point2D(topLeft.x, topLeft.y),
                new Point2D(topRight.x, topRight.y),
                new Point2D(bottomRight.x, bottomRight.y),
                new Point2D(bottomLeft.x, bottomLeft.y)
        );
    }

    public BufferedImage rectifyAndSavePreview(
            BufferedImage rawImage,
            QuadPoints detectedQuad,
            int targetWidth,
            int targetHeight,
            int margin) throws IOException {

        BufferedImage rectifiedImage = perspectiveRectifier.rectifyPerspective(
                rawImage, detectedQuad, targetWidth, targetHeight, margin);

        if (savePreprocessed) {
            Files.createDirectories(preprocessedDir);
            String baseName = stripExtension(sourceImagePath.getFileName().toString());

            BufferedImage overlayImage = perspectiveRectifier.renderDebugOverlay(rawImage, detectedQuad);
            writeSecureImage(overlayImage, "01_QUAD_OVERLAY_" + baseName + ".jpg", "jpg");
            writeSecureImage(rectifiedImage, "02_RECTIFIED_" + baseName + ".png", "png");
        }

        return rectifiedImage;
    }

    private void writeSecureImage(BufferedImage image, String fileName, String format) throws IOException {
        String safeFileName = fileName.replace("[^a-zA-Z0-9._-]", "_");
        Path targetPath = preprocessedDir.resolve(safeFileName);
        
        if(!targetPath.startsWith(preprocessedDir)) {
        	throw new SecurityException("Path traversal attempt detected: " + fileName);
        }
        
        Path tempPath = Files.createTempFile(preprocessedDir, "tmp_", ".png");
        try {
        	try(OutputStream out = Files.newOutputStream(tempPath, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)){
        		boolean written = ImageIO.write(image, "png", out);
        		if(!written) {
        			throw new IOException("No suitable PNG ImageWriter found for: "+ targetPath);
        		}
        	}
        	Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            System.out.printf("[DEBUG] Overwritten: %s | size=%d B | modified=%s%n",
                    targetPath.getFileName(),
                    Files.size(targetPath),
                    Files.getLastModifiedTime(targetPath));
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to overwrite " + targetPath + " (file locked?): " + e.getMessage());
            Files.deleteIfExists(tempPath);
            throw e;
        }
        
    }

    private String stripExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex > 0) ? fileName.substring(0, dotIndex) : fileName;
    }
}