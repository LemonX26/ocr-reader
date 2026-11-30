package com.primetals.ocr.image_data_extractor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlText;

import lombok.Data;

@Data
public class GridColumn {

    @JacksonXmlProperty(isAttribute = true, localName = "isValidator")
    private boolean isValidator;

    @JacksonXmlText
    private String name;

    // Argument-less constructor (for complex tags with attributes)
    public GridColumn() {
    }
    // Single-argument constructor (for simple text tags, e.g., <column>C</column>)
    public GridColumn(String name) {
        this.name = name;
        this.isValidator = false;
    }
}