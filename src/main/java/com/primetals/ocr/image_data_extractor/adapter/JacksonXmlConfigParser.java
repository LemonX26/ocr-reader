package com.primetals.ocr.image_data_extractor.adapter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.exc.StreamReadException;
import com.fasterxml.jackson.databind.DatabindException;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.primetals.ocr.image_data_extractor.model.GridColumn;
import com.primetals.ocr.image_data_extractor.model.RoiDefinition;
import com.primetals.ocr.image_data_extractor.model.RoiGridConfig;
import com.primetals.ocr.image_data_extractor.model.XmlConfiguration;
import com.primetals.ocr.image_data_extractor.port.XmlConfigParser;

@Component
public class JacksonXmlConfigParser implements XmlConfigParser {

	private final XmlMapper xmlMapper = new XmlMapper();
	@Override
	public XmlConfiguration parse(String configFilePath) throws DatabindException, IOException {
		System.out.println("Starting to parse the XML file from the following path: "+configFilePath);
		File file = new File(configFilePath);
		
		if(!file.exists() || !file.isFile()) {
			System.err.println("[Crititcial Error] Configuration file does not exist under path "+file.getAbsolutePath());
			throw new RuntimeException(new FileNotFoundException("File is not found: " + file.getAbsolutePath()));
		}
		
		try {
			XmlConfiguration config = xmlMapper.readValue(file, XmlConfiguration.class);
			if(config == null) {
				throw new IllegalStateException("Mapped object XmlConfiguration is null");
			}
			List<RoiDefinition> allRegions = new ArrayList<>();
			//If the file has traditional ROIs defined, we retain them
			if(config.getFlatRegions() != null) {
			    allRegions.addAll(config.getFlatRegions());
			}
			// Converting roiGrid grids to the coordinates of individual cells
			if(config.getGrids() != null) {
				for (RoiGridConfig grid : config.getGrids()) {
					allRegions.addAll(flattenGrid(grid));
				}
			}
			
			config.setFlatRegions(allRegions);
			System.out.println("[SUCCESS] Loaded successfully: " + allRegions.size());
			
			return config;
		} catch (StreamReadException e) {
            System.err.println("[PARSING ERROR XML] File: " + file.getAbsolutePath());
            System.err.println("Error: " + e.getMessage());      
			e.printStackTrace();
			throw new RuntimeException("Failed to parse the XML configuration from the file: " + file.getAbsolutePath());
		} 
	}
	//  Algorithm for converting a mesh into flat tiles
	private List<RoiDefinition> flattenGrid(RoiGridConfig roiGridConfig) {
		List<RoiDefinition> regions = new ArrayList<>();
		if (roiGridConfig.getGridName().equals("UpperTableChemicalElements")) 
		{
			System.out.println("MAX ROWS: " +roiGridConfig.getMaxRows());
			for (int row = 0; row < roiGridConfig.getMaxRows(); row++) {
				int currentX = roiGridConfig.getStartX();
				int currentY = roiGridConfig.getStartY()  + (row * roiGridConfig.getYSpacing());
				
				for (GridColumn column : roiGridConfig.getColumns()) {
					RoiDefinition roiDefinition = new RoiDefinition();
					
					roiDefinition.setFieldName(column.getName() + "_" + roiGridConfig.getGridName() + "_Row"+ row);
					roiDefinition.setOffSetX(currentX);
					roiDefinition.setOffSetY(currentY);
					roiDefinition.setWidth(roiGridConfig.getCellWidth());
					roiDefinition.setHeight(roiGridConfig.getCellHeight());
					
					roiDefinition.setExpectedDataType(column.isValidator() ? "TEXT" : "NUMERIC");
					
					regions.add(roiDefinition);
					currentX += roiGridConfig.getXSpacing();
					System.out.println("Current position X: "+ currentX +" Position Y: "+ currentY);
				}
				
			}
		}
		return regions;
	}

}
