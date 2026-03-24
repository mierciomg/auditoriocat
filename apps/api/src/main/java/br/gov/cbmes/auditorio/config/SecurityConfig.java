package br.gov.cbmes.auditorio.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    DaoAuthenticationProvider authProvider(UserDetailsService userDetailsService, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider authProvider,
            SecurityContextRepository securityContextRepository
    ) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .securityContext(sc -> sc.securityContextRepository(securityContextRepository))
                .authenticationProvider(authProvider)

                .authorizeHttpRequests(auth -> auth
                        // Actuator
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()

                        // ==========================
                        // PÚBLICO: calendário + termo
                        // ==========================
                        .requestMatchers(HttpMethod.GET, "/api/reservas/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/reservas").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/public/termos/consentimento/ativo").permitAll()

                        // ==========================
                        // PÚBLICO: CHECK-IN / CHECK-OUT (token)
                        // ==========================
                        .requestMatchers(HttpMethod.GET,  "/api/public/checkin/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/checkin/**").permitAll()
                        .requestMatchers(HttpMethod.GET,  "/api/public/checkout/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/checkout/**").permitAll()

                        // ✅ Se você estiver usando também /api/public/checklists/** (form/submit), libera aqui
                        .requestMatchers(HttpMethod.GET,  "/api/public/checklists/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/checklists/**").permitAll()

                        // ==========================
                        // PÚBLICO: AUTH (sessão)
                        // ==========================
                        .requestMatchers("/api/auth/**").permitAll()

                        // ==========================
                        // RESTRITO: ADMIN
                        // ==========================
                        .requestMatchers("/api/admin/usuarios/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/configuracoes/**").hasRole("ADMIN")

                        // ✅ ADMIN: cadastro/edição de templates/perguntas/opções (novo)
                        // - rota original do backend:
                        .requestMatchers("/api/admin/checklists/**").hasRole("ADMIN")
                        // - rota que o front chama:
                        .requestMatchers("/api/checklists/**").hasRole("ADMIN")

                        // ==========================
                        // RESTRITO: portal interno (qualquer /api/admin/** exige login)
                        // ==========================
                        .requestMatchers("/api/admin/**").authenticated()

                        // Anexo: restrito
                        .requestMatchers(HttpMethod.GET, "/api/reservas/*/anexo").authenticated()

                        // Preflight CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
