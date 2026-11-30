package com.primetals.ocr.image_data_extractor.model;

import java.util.Collections;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

import lombok.Data;

@Data
@JacksonXmlRootElement(localName = "xmlConfiguration")
public class XmlConfiguration {

	@JacksonXmlProperty(localName = "anchor")
	private AnchorConfig anchorConfig; // path to graphic file pattern
	
	@JsonIgnore
	private List<RoiDefinition> flatRegions; // list of all areas to cut. Define in file.
	
	@JacksonXmlProperty(localName = "perspectiveConfig")
    private PerspectiveConfig perspectiveConfig;

    @JacksonXmlElementWrapper(localName = "regions")
    @JacksonXmlProperty(localName = "roiGrid")
    private List<RoiGridConfig> grids = Collections.emptyList();//objects from XML file
	/*
	// 2. Adnotacje dla siatki wrzucamy czysto nad getter, tak jak robiliśmy to w RoiGridConfig
    public List<RoiGridConfig> getGrids() { 
        return grids; 
    }
    public void setGrids(List<RoiGridConfig> grids) { 
        this.grids = grids; 
    }
    */
	
	
} 
