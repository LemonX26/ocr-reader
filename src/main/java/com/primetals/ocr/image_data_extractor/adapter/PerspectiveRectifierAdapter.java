package com.primetals.ocr.image_data_extractor.adapter;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

/**
 * Pure Java, stateless perspective rectification adapter using 4-point Inverse Homography (DLT)
 * and bilinear interpolation on flat int[] buffers.
 */
@Component
public class PerspectiveRectifierAdapter {

    private static final double SINGULAR_MATRIX_EPSILON = 1e-10;

    @Getter
    @AllArgsConstructor
    public static final class Point2D {
        private final double x;
        private final double y;
    }

    @Getter
    @AllArgsConstructor
    public static final class QuadPoints {
        private final Point2D topLeft;
        private final Point2D topRight;
        private final Point2D bottomRight;
        private final Point2D bottomLeft;

        public Point2D[] asArray() {
            return new Point2D[] { topLeft, topRight, bottomRight, bottomLeft };
        }
    }

    public BufferedImage rectifyPerspective(
            BufferedImage sourceImage,
            QuadPoints sourceQuad,
            int targetWidth,
            int targetHeight) {
        return rectifyPerspective(sourceImage, sourceQuad, targetWidth, targetHeight, 0);
    }

    /**
     * Rectifies perspective mapping sourceQuad onto the target canvas inset by {@code margin} pixels.
     */
    public BufferedImage rectifyPerspective(
            BufferedImage sourceImage,
            QuadPoints sourceQuad,
            int targetWidth,
            int targetHeight,
            int margin) {
        if (sourceImage == null || sourceQuad == null) {
            throw new IllegalArgumentException("Source image and sourceQuad cannot be null");
        }
        if (targetWidth <= 0 || targetHeight <= 0) {
            throw new IllegalArgumentException("Target dimensions must be positive");
        }
        if (margin < 0 || (margin * 2) >= targetWidth || (margin * 2) >= targetHeight) {
            throw new IllegalArgumentException("Invalid margin for target resolution: " + margin);
        }

        validateQuadGeometry(sourceQuad);

        QuadPoints targetQuad = new QuadPoints(
                new Point2D(margin, margin),
                new Point2D(targetWidth - 1.0 - margin, margin),
                new Point2D(targetWidth - 1.0 - margin, targetHeight - 1.0 - margin),
                new Point2D(margin, targetHeight - 1.0 - margin)
        );

        // Inverse homography: Target (u, v) -> Source (x, y)
        double[] invH = computeHomographyMatrix(targetQuad, sourceQuad);

        int srcWidth = sourceImage.getWidth();
        int srcHeight = sourceImage.getHeight();
        int[] srcPixels = sourceImage.getRGB(0, 0, srcWidth, srcHeight, null, 0, srcWidth);

        BufferedImage output = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        int[] dstPixels = ((DataBufferInt) output.getRaster().getDataBuffer()).getData();

        double h0 = invH[0], h1 = invH[1], h2 = invH[2];
        double h3 = invH[3], h4 = invH[4], h5 = invH[5];
        double h6 = invH[6], h7 = invH[7];

        for (int v = 0; v < targetHeight; v++) {
            int dstRowOffset = v * targetWidth;
            double numXBase = h1 * v + h2;
            double numYBase = h4 * v + h5;
            double denBase = h7 * v + 1.0;

            for (int u = 0; u < targetWidth; u++) {
                double w = h6 * u + denBase;
                double srcX = (h0 * u + numXBase) / w;
                double srcY = (h3 * u + numYBase) / w;

                dstPixels[dstRowOffset + u] = sampleBilinear(srcPixels, srcWidth, srcHeight, srcX, srcY);
            }
        }

        return output;
    }

    public BufferedImage renderDebugOverlay(BufferedImage sourceImage, QuadPoints sourceQuad) {
        if (sourceImage == null || sourceQuad == null) {
            throw new IllegalArgumentException("Source image and sourceQuad cannot be null");
        }

        BufferedImage overlay = new BufferedImage(
                sourceImage.getWidth(),
                sourceImage.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g2d = overlay.createGraphics();
        try {
            g2d.drawImage(sourceImage, 0, 0, null);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Point2D[] corners = sourceQuad.asArray();
            String[] labels = { "TopLeft", "TopRight", "BottomRight", "BottomLeft" };

            g2d.setColor(Color.GREEN);
            g2d.setStroke(new BasicStroke(6.0f));
            for (int i = 0; i < 4; i++) {
                Point2D p1 = corners[i];
                Point2D p2 = corners[(i + 1) % 4];
                g2d.drawLine((int) Math.round(p1.getX()), (int) Math.round(p1.getY()),
                        (int) Math.round(p2.getX()), (int) Math.round(p2.getY()));
            }

            g2d.setFont(new Font("SansSerif", Font.BOLD, 36));
            int markerRadius = 14;
            for (int i = 0; i < 4; i++) {
                int cx = (int) Math.round(corners[i].getX());
                int cy = (int) Math.round(corners[i].getY());
                g2d.setColor(Color.RED);
                g2d.fillOval(cx - markerRadius, cy - markerRadius, markerRadius * 2, markerRadius * 2);
                g2d.setColor(Color.YELLOW);
                g2d.drawString(labels[i] + " (" + cx + "," + cy + ")", cx + markerRadius + 6, cy);
            }
        } finally {
            g2d.dispose();
        }

        return overlay;
    }

    private void validateQuadGeometry(QuadPoints quad) {
        Point2D topLeft = quad.getTopLeft();
        Point2D topRight = quad.getTopRight();
        Point2D bottomRight = quad.getBottomRight();
        Point2D bottomLeft = quad.getBottomLeft();

        if (topLeft.getX() >= topRight.getX() || bottomLeft.getX() >= bottomRight.getX()
                || topLeft.getY() >= bottomLeft.getY() || topRight.getY() >= bottomRight.getY()) {
            throw new IllegalArgumentException("Invalid quad corner ordering (possible TL/BL or TR/BR swap)");
        }

        Point2D[] pts = quad.asArray();
        for (int i = 0; i < 4; i++) {
            Point2D p0 = pts[i];
            Point2D p1 = pts[(i + 1) % 4];
            Point2D p2 = pts[(i + 2) % 4];

            // Screen coordinates (Y down): clockwise convex quad has strictly positive cross product
            double cross = (p1.getX() - p0.getX()) * (p2.getY() - p1.getY())
                    - (p1.getY() - p0.getY()) * (p2.getX() - p1.getX());
            if (cross <= 0.0) {
                throw new IllegalArgumentException("Quad is non-convex, self-intersecting, or reversed");
            }
        }
    }

    private int sampleBilinear(int[] srcPixels, int width, int height, double x, double y) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);

        if (x0 < 0 || y0 < 0 || x0 >= width - 1 || y0 >= height - 1) {
            return 0x000000;
        }

        double dx = x - x0;
        double dy = y - y0;
        double invDx = 1.0 - dx;
        double invDy = 1.0 - dy;

        int row0 = y0 * width + x0;
        int row1 = row0 + width;

        int p00 = srcPixels[row0];
        int p10 = srcPixels[row0 + 1];
        int p01 = srcPixels[row1];
        int p11 = srcPixels[row1 + 1];

        double w00 = invDx * invDy;
        double w10 = dx * invDy;
        double w01 = invDx * dy;
        double w11 = dx * dy;

        int r = (int) (((p00 >> 16) & 0xFF) * w00 + ((p10 >> 16) & 0xFF) * w10
                + ((p01 >> 16) & 0xFF) * w01 + ((p11 >> 16) & 0xFF) * w11);
        int g = (int) (((p00 >> 8) & 0xFF) * w00 + ((p10 >> 8) & 0xFF) * w10
                + ((p01 >> 8) & 0xFF) * w01 + ((p11 >> 8) & 0xFF) * w11);
        int b = (int) ((p00 & 0xFF) * w00 + (p10 & 0xFF) * w10
                + (p01 & 0xFF) * w01 + (p11 & 0xFF) * w11);

        return (r << 16) | (g << 8) | b;
    }

    private double[] computeHomographyMatrix(QuadPoints from, QuadPoints to) {
        Point2D[] src = from.asArray();
        Point2D[] dst = to.asArray();

        double[][] matrix = new double[8][9];

        for (int i = 0; i < 4; i++) {
            double u = src[i].getX();
            double v = src[i].getY();
            double x = dst[i].getX();
            double y = dst[i].getY();

            int row1 = i * 2;
            matrix[row1][0] = u;
            matrix[row1][1] = v;
            matrix[row1][2] = 1.0;
            matrix[row1][3] = 0.0;
            matrix[row1][4] = 0.0;
            matrix[row1][5] = 0.0;
            matrix[row1][6] = -u * x;
            matrix[row1][7] = -v * x;
            matrix[row1][8] = x;

            int row2 = row1 + 1;
            matrix[row2][0] = 0.0;
            matrix[row2][1] = 0.0;
            matrix[row2][2] = 0.0;
            matrix[row2][3] = u;
            matrix[row2][4] = v;
            matrix[row2][5] = 1.0;
            matrix[row2][6] = -u * y;
            matrix[row2][7] = -v * y;
            matrix[row2][8] = y;
        }

        return solveGaussianElimination(matrix);
    }

    private double[] solveGaussianElimination(double[][] matrix) {
        int n = 8;
        for (int col = 0; col < n; col++) {
            int pivotRow = col;
            double maxVal = Math.abs(matrix[col][col]);
            for (int row = col + 1; row < n; row++) {
                double val = Math.abs(matrix[row][col]);
                if (val > maxVal) {
                    maxVal = val;
                    pivotRow = row;
                }
            }

            if (maxVal < SINGULAR_MATRIX_EPSILON) {
                throw new IllegalStateException("Singular homography matrix: reference anchor points may be collinear");
            }

            double[] temp = matrix[col];
            matrix[col] = matrix[pivotRow];
            matrix[pivotRow] = temp;

            for (int row = col + 1; row < n; row++) {
                double factor = matrix[row][col] / matrix[col][col];
                for (int k = col; k <= n; k++) {
                    matrix[row][k] -= factor * matrix[col][k];
                }
            }
        }
        jdsjjgfjfj.gdfg()

        double[] solution = new double[n];
        for (int row = n - 1; row >= 0; row--) {
            double sum = matrix[row][n];
            for (int col = row + 1; col < n; col++) {
                sum -= matrix[row][col] * solution[col];
            }
            solution[row] = sum / matrix[row][row];
        }
        return solution;
    }
}