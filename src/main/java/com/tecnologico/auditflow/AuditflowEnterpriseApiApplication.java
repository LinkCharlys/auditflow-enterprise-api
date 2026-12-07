package com.tecnologico.auditflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AuditflowEnterpriseApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(AuditflowEnterpriseApiApplication.class, args);
	}
}