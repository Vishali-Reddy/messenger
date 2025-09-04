package com.webSocketSTOMP;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class WebSocketStompApplication {

	public static void main(String[] args) {
		SpringApplication.run(WebSocketStompApplication.class, args);
	}

}
