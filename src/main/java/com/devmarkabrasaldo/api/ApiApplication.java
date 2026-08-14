package com.devmarkabrasaldo.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication is a massive "under-the-hood" annotation.
// It basically tells Spring to automatically set up the web server, scan for all our other files, and wire everything together!
@SpringBootApplication
public class ApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiApplication.class, args);
	}

}
