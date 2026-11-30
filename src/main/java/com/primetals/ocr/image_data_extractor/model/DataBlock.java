package com.primetals.ocr.image_data_extractor.model;

import java.util.List;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DataBlock {
	AnchorConfig anchorConfig;
	List<RoiDefinition> rois;
}
