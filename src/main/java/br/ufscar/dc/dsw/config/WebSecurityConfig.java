package br.ufscar.dc.dsw.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import br.ufscar.dc.dsw.security.InternalGetRequestCache;
import br.ufscar.dc.dsw.security.RetornoAutenticacaoSeguro;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class WebSecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public InternalGetRequestCache requestCache() {
        return new InternalGetRequestCache();
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler(InternalGetRequestCache requestCache) {
        return new RetornoAutenticacaoSeguro(requestCache, "/gatos/meus");
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           SessionRegistry sessionRegistry,
                                           InternalGetRequestCache requestCache,
                                           AuthenticationSuccessHandler authenticationSuccessHandler) throws Exception {
        http
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                .requestMatchers("/gatos/meus", "/gatos/novo", "/gatos/*/editar").authenticated()
                .requestMatchers("/", "/login", "/usuarios/cadastro", "/error", "/favicon.ico", "/css/**", "/webjars/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/gatos/*", "/gatos/*/foto").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .failureUrl("/login?erro")
                .successHandler(authenticationSuccessHandler)
                .permitAll())
            .requestCache(cache -> cache.requestCache(requestCache))
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll())
            .sessionManagement(session -> {
                session.sessionFixation(fixation -> fixation.changeSessionId());
                session.maximumSessions(-1).sessionRegistry(sessionRegistry).expiredUrl("/login?sessaoEncerrada");
            });

        return http.build();
    }
}
