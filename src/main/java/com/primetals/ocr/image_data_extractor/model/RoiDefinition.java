package com.primetals.ocr.image_data_extractor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/*
 * ROI - Region of Interest
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoiDefinition {
	private String fieldName; //name of read value
	private int offSetX; // position x of Anchor
	private int offSetY; // position y of Anchor
	private int width; // width of cutting area
	private int height; // height of cutting are
	private String expectedDataType; // information for OCR (e.g "NUMERIC", "TEXT")
}
