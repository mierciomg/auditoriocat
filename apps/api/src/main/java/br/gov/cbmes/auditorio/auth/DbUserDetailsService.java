package br.gov.cbmes.auditorio.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class DbUserDetailsService implements UserDetailsService {

    private final JdbcTemplate jdbc;

    public DbUserDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var sql = """
            SELECT u.LOGIN, u.SENHA_HASH, u.ATIVO, p.NOME AS PERFIL
            FROM TB_USUARIO u
            JOIN TB_PERFIL p ON p.ID = u.PERFIL_ID
            WHERE UPPER(u.LOGIN) = UPPER(?)
        """;

        var users = jdbc.query(sql, (rs, rowNum) -> {
            String login = rs.getString("LOGIN");
            String senhaHash = rs.getString("SENHA_HASH");
            String ativo = rs.getString("ATIVO");
            String perfilDb = rs.getString("PERFIL");

            boolean enabled = "S".equalsIgnoreCase(ativo);

            // Converte o valor do banco para ROLE_... conhecida
            String role = mapPerfilToRole(perfilDb);

            List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(role));

            return User.builder()
                    .username(login)
                    .password(senhaHash)
                    .authorities(authorities)
                    .disabled(!enabled)
                    .build();
        }, username);

        if (users.isEmpty()) {
            throw new UsernameNotFoundException("Usuário não encontrado: " + username);
        }

        return users.get(0);
    }

    /**
     * Mapeia TB_PERFIL.NOME (banco) para roles oficiais do sistema.
     *
     * Aceita variações comuns:
     * - "ADMIN", "ADMINISTRADOR"
     * - "INTERNA", "TRATA_INTERNA"
     * - "EXTERNA", "TRATA_EXTERNA"
     * - "AMBAS", "INTERNA_EXTERNA", "TRATA_AMBAS"
     */
    private String mapPerfilToRole(String perfilDb) {
        if (perfilDb == null) {
            // padrão seguro (ajuste se preferir negar acesso)
            return "ROLE_TRATA_INTERNA";
        }

        String p = perfilDb.trim().toUpperCase(Locale.ROOT);

        // normaliza alguns caracteres comuns
        p = p.replace('Ç', 'C')
                .replace('Ã', 'A')
                .replace('Á', 'A')
                .replace('À', 'A')
                .replace('Â', 'A')
                .replace('É', 'E')
                .replace('Ê', 'E')
                .replace('Í', 'I')
                .replace('Ó', 'O')
                .replace('Ô', 'O')
                .replace('Õ', 'O')
                .replace('Ú', 'U');

        if (p.contains("ADMIN")) return "ROLE_ADMIN";

        // "AMBAS", "INTERNA_EXTERNA", "INTERNAS E EXTERNAS", etc.
        if (p.contains("AMBAS") || (p.contains("INTERNA") && p.contains("EXTERNA")) || p.contains("INTERNA_EXTERNA")) {
            return "ROLE_TRATA_AMBAS";
        }

        if (p.contains("EXTERNA")) return "ROLE_TRATA_EXTERNA";
        if (p.contains("INTERNA")) return "ROLE_TRATA_INTERNA";

        // fallback: se no banco já vier "ROLE_X", respeita
        if (p.startsWith("ROLE_")) return p;

        // fallback final: tenta "ROLE_<PERFIL>"
        return "ROLE_" + p;
    }
}
