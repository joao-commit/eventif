package br.edu.ifce.eventif.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
				.authorizeHttpRequests(autorizacao -> autorizacao
						.requestMatchers("/", "/eventos/**", "/cadastro", "/login", "/css/**", "/js/**",
								"/images/**", "/webjars/**", "/error", "/favicon.ico")
						.permitAll()
						.requestMatchers("/minhas-inscricoes", "/minhas-inscricoes/**")
						.hasRole("PARTICIPANTE")
						.requestMatchers("/organizador/**").hasRole("ORGANIZADOR")
						.requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.formLogin(formulario -> formulario
						.loginPage("/login")
						.loginProcessingUrl("/login")
						.defaultSuccessUrl("/")
						.failureUrl("/login?error")
						.permitAll())
				.logout(saida -> saida
						.logoutUrl("/logout")
						.logoutSuccessUrl("/login?logout")
						.invalidateHttpSession(true)
						.clearAuthentication(true)
						.deleteCookies("JSESSIONID"));
		return http.build();
	}

}
