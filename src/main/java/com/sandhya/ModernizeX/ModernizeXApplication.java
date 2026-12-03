package com.sandhya.ModernizeX;

import com.sandhya.ModernizeX.config.SourceIngestionProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(SourceIngestionProperties.class)
public class ModernizeXApplication {

	public static void main(String[] args) {
		SpringApplication.run(ModernizeXApplication.class, args);
	}

}
