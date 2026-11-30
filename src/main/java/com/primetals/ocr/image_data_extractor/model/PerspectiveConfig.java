package com.primetals.ocr.image_data_extractor.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PerspectiveConfig {

    @JacksonXmlProperty(isAttribute = true, localName = "targetWidth")
    private int targetWidth;

    @JacksonXmlProperty(isAttribute = true, localName = "targetHeight")
    private int targetHeight;

    @JacksonXmlProperty(isAttribute = true, localName = "margin")
    private int margin;

    @JacksonXmlProperty(localName = "topLeft")
    private AnchorConfig topLeft;

    @JacksonXmlProperty(localName = "topRight")
    private AnchorConfig topRight;

    @JacksonXmlProperty(localName = "bottomRight")
    private AnchorConfig bottomRight;

    @JacksonXmlProperty(localName = "bottomLeft")
    private AnchorConfig bottomLeft;
}