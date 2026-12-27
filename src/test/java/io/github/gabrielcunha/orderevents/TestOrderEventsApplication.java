package io.github.gabrielcunha.orderevents;

import org.springframework.boot.SpringApplication;

public class TestOrderEventsApplication {

	public static void main(String[] args) {
		SpringApplication.from(OrderEventsApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
