/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 *
 * @author josem
 */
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
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/eventos", "/eventos/**",
                                "/css/**", "/js/**", "/img/**", "/webjars/**",
                                "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/login", "/auth/**").permitAll()
                        .requestMatchers("/acceso_denegado").permitAll()
                        .requestMatchers("/organizador/solicitud").hasRole("COMPRADOR")
                        .requestMatchers("/admin/**")
                        .hasRole("ADMINISTRADOR")
                        .requestMatchers("/organizador/eventos/**").hasAnyRole("ORGANIZADOR", "ADMINISTRADOR")
                        .requestMatchers("/carrito/**").permitAll()
                        .requestMatchers("/pago/**", "/compras/**").hasRole("COMPRADOR")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/eventos")
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(exceptions -> exceptions // NUEVO
                        .accessDeniedPage("/acceso_denegado")
                )
                .sessionManagement(session -> session
                        .maximumSessions(1)
                        .maxSessionsPreventsLogin(false)
                        .sessionRegistry(sessionRegistry())
                );

        return http.build();
    }
    

    // Registro de sesiones: permite cerrar la sesión de un usuario desactivado (HU 22).
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    // ESTO ES PARA MANTENER ACTUALIZADO QUE SIEMPRE SEA 1 INICIO DE SESIÓN
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }
}