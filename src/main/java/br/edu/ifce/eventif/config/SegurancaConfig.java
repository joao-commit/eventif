package br.edu.ifce.eventif.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuracao minima de seguranca desta etapa: expoe o PasswordEncoder usado
 * pelos servicos. A configuracao de rotas e login sera adicionada junto com os
 * controllers.
 */
@Configuration
public class SegurancaConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

}
