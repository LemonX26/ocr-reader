package com.primetals.ocr.image_data_extractor;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import com.primetals.ocr.image_data_extractor.service.ImageProccessingService;

/**
 * Hello world!
 *
 */
@SpringBootApplication
public class App 
{
    public static void main( String[] args )
    {
        SpringApplication.run(App.class, args);
    }
    
    @Bean
    public CommandLineRunner runTest(ImageProccessingService imageProccessingService) {
    	return args -> {
            System.out.println("--- Start testu wycinania i OCR ---");

            String xmlPath = "src/main/resources/config.xml";
            String outputDir = "files/out/debug_cuts";

            imageProccessingService.processImage(xmlPath, outputDir);

            System.out.println("--- Test finished ---");
        };
    }
}

/*NOTES
 * Uzyc biblioteki PaddleOCR jakby Tess nie zadzialal
 * Uzywac biblioteki Image
 * Zcztac wszystkie dne pierwiastkow, ale odczytywac tylko dla tych przy wierszach z CC. 
 * Potem nadpisywac te pierwiastki, merge z tym, ze najwazniejsza informacja jest ta ostartnia.
 * fix size do pliku konfiguracji
 * */
 