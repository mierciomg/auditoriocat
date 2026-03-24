package br.gov.cbmes.auditorio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AuditorioApplication {
	public static void main(String[] args) {
		SpringApplication.run(AuditorioApplication.class, args);
	}
}
