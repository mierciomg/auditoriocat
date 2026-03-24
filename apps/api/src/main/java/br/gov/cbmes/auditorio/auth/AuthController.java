package br.gov.cbmes.auditorio.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AuthPasswordService authPasswordService;

    public AuthController(AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository,
                          AuthPasswordService authPasswordService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.authPasswordService = authPasswordService;
    }

    public record LoginRequest(
            @NotBlank String login,
            @NotBlank String senha
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank String loginOuEmail
    ) {}

    public record ChangePasswordRequest(
            @NotBlank String senhaAtual,
            @NotBlank String novaSenha
    ) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req,
                                   HttpServletRequest request,
                                   HttpServletResponse response) {

        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.login(), req.senha())
        );

        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        // grava no HttpSession (cria a sessão/JSESSIONID)
        securityContextRepository.saveContext(context, request, response);

        // opcional: informar se deve trocar senha no 1º acesso
        boolean mustChangePassword = authPasswordService.mustChangePassword(auth.getName());

        return ResponseEntity.ok(Map.of(
                "ok", true,
                "mustChangePassword", mustChangePassword
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();

        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        return ResponseEntity.ok(Map.of("ok", true));
    }

    /**
     * Esqueci minha senha:
     * - usuário informa login OU email
     * - sistema gera senha temporária, salva bcrypt, marca PRIMEIRO_ACESSO='S'
     * - envia e-mail (resposta sempre genérica para não “vazar” existência de usuário)
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authPasswordService.requestTemporaryPassword(req.loginOuEmail());

        // sempre genérico (mesmo se não existir usuário)
        return ResponseEntity.ok(Map.of(
                "ok", true,
                "message", "Se existir uma conta com os dados informados, enviaremos um e-mail com instruções."
        ));
    }

    /**
     * Troca de senha (para primeiro acesso / senha temporária)
     * Requer estar logado.
     */
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                            Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("ok", false));
        }

        authPasswordService.changePassword(auth.getName(), req.senhaAtual(), req.novaSenha());

        return ResponseEntity.ok(Map.of("ok", true));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("authenticated", false));
        }

        List<String> roles = auth.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        String perfil = roles.isEmpty() ? null : roles.get(0);
        boolean isAdmin = roles.contains("ROLE_ADMIN");

        boolean mustChangePassword = authPasswordService.mustChangePassword(auth.getName());

        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "login", auth.getName(),
                "roles", roles,
                "perfil", perfil,
                "isAdmin", isAdmin,
                "mustChangePassword", mustChangePassword
        ));
    }
}
