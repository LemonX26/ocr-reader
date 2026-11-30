package com.primetals.ocr.image_data_extractor.port;

import java.io.IOException;

import com.fasterxml.jackson.databind.DatabindException;
import com.primetals.ocr.image_data_extractor.model.XmlConfiguration;

public interface XmlConfigParser {
	public XmlConfiguration parse(String configFilePath) throws DatabindException, IOException;
}
