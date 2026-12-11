package com.ggaek.codet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableCaching
@EnableTransactionManagement
@EnableJpaRepositories(basePackages = "com.ggaek.codet.repository")
public class CodeTApplication {

	public static void main(String[] args) {
		SpringApplication.run(CodeTApplication.class, args);
	}

}
