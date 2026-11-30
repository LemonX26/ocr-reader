package com.primetals.ocr.image_data_extractor.model;

import java.util.Collections;
import java.util.List;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RoiGridConfig {

    @JacksonXmlProperty(localName = "gridName")
    private String gridName;

    @JacksonXmlProperty(localName = "anchor")
    private AnchorConfig anchorConfig;

    @JacksonXmlProperty(localName = "startX")
    private int startX;

    @JacksonXmlProperty(localName = "startY")
    private int startY;

    @JacksonXmlProperty(localName = "cellWidth")
    private int cellWidth;

    @JacksonXmlProperty(localName = "cellHeight")
    private int cellHeight;

    @JacksonXmlProperty(localName = "xSpacing")
    private int xSpacing;

    @JacksonXmlProperty(localName = "ySpacing")
    private int ySpacing;

    @JacksonXmlProperty(localName = "maxRows")
    private int maxRows;

    @JacksonXmlElementWrapper(localName = "columns")
    @JacksonXmlProperty(localName = "column")
    private List<GridColumn> columns = Collections.emptyList();

    public int getRelativeStartX() {
        return startX - anchorConfig.getExpectedX();
    }

    public int getRelativeStartY() {
        return startY - anchorConfig.getExpectedY();
    }
}