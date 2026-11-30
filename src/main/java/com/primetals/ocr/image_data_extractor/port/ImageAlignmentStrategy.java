package com.primetals.ocr.image_data_extractor.port;

import java.awt.Point;
import java.awt.image.BufferedImage;

import com.primetals.ocr.image_data_extractor.model.AnchorConfig;

public interface ImageAlignmentStrategy {
	
	/**
     * Szuka wzorca (anchora) na zdjęciu bazowym w ograniczonym promieniu[cite: 11]
     * i zwraca wektor przesunięcia jako java.awt.Point (gdzie x = deltaX, y = deltaY).
     *
     * @param sourceImage      Surowe zdjęcie monitora z aparatu[cite: 11]
     * @param anchorConfig Definicja lokalnego anchora dla konkretnego bloku/tabeli (z XML)[cite: 11]
     * @return Obiekt Point reprezentujący przesunięcie (deltaX, deltaY) względem pozycji bazowej
     */
	Point findAnchorPosition(BufferedImage rawImage, AnchorConfig anchorConfig);
};
