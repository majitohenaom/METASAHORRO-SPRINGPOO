package com.sena.springpoo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuración de seguridad de la aplicación.
 * <p>
 * Deshabilita CSRF para simplificar el formulario de login manual.
 * Permite todas las rutas públicamente (la autenticación se gestiona en ControllerUsuarios).
 * Provee un PasswordEncoder BCrypt para cifrar contraseñas de usuarios.
 * </p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * PasswordEncoder con BCrypt para hashear contraseñas de usuario.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * UserDetailsService dummy para evitar la generación automática de la contraseña de
     * desarrollo por Spring Security. La autenticación real se hace manualmente en
     * {@link com.sena.springpoo.controller.ControllerUsuarios}.
     */
    @Bean
    public UserDetailsService userDetailsService() {
        // Se provee un UserDetailsService vacío para suprimir el aviso de contraseña generada
        return new InMemoryUserDetailsManager();
    }

    /**
     * Cadena de filtros de seguridad HTTP.
     * <ul>
     *   <li>CSRF deshabilitado (la app usa formularios simples con autenticación manual).</li>
     *   <li>Todas las rutas son públicas; la lógica de login está en el controlador.</li>
     *   <li>Logout redirige a /login.</li>
     * </ul>
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                // Todas las rutas son públicas; la autenticación manual se hace en ControllerUsuarios
                .anyRequest().permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login")
                .permitAll()
            );

        return http.build();
    }
}