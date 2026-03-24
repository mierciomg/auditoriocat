package br.gov.cbmes.auditorio.admin.usuario;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class UsuarioAdminService {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public UsuarioAdminService(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    // =========================
    // DTOs (records) — padrão do projeto
    // =========================

    public record PerfilView(
            Long id,
            String nome,
            String descricao,
            String ativo
    ) {}

    public record UsuarioAdminView(
            Long id,
            String nome,
            String email,
            String telefone,
            String login,
            String ativo,           // 'S'/'N'
            String primeiroAcesso,  // 'S'/'N'
            Long perfilId,
            String perfilNome
    ) {}

    public record UsuarioCreateRequest(
            String nome,
            String email,
            String telefone,
            String login,
            Long perfilId,
            String senhaInicial // opcional; se vier null/vazia, gera padrão
    ) {}

    public record UsuarioUpdateRequest(
            String nome,
            String email,
            String telefone,
            String login,
            Long perfilId,
            String ativo // 'S'/'N' opcional (se quiser editar em um único PUT)
    ) {}

    // =========================
    // PERFIS
    // =========================

    @Transactional(readOnly = true)
    public List<PerfilView> listarPerfisAtivos() {
        var sql = """
            SELECT p.ID, p.NOME, p.DESCRICAO, p.ATIVO
            FROM TB_PERFIL p
            WHERE p.ATIVO = 'S'
            ORDER BY p.NOME
        """;

        return jdbc.query(sql, (rs, rowNum) ->
                new PerfilView(
                        rs.getLong("ID"),
                        rs.getString("NOME"),
                        rs.getString("DESCRICAO"),
                        rs.getString("ATIVO")
                )
        );
    }

    // =========================
    // USUÁRIOS (LISTAR)
    // =========================

    /**
     * Lista usuários com filtro opcional "q" (busca em nome, login e email).
     */
    @Transactional(readOnly = true)
    public List<UsuarioAdminView> listar(String q) {
        boolean temQ = q != null && !q.trim().isEmpty();
        String qLike = temQ ? "%" + q.trim().toUpperCase() + "%" : null;

        var sql = """
            SELECT
                u.ID,
                u.NOME,
                u.EMAIL,
                u.TELEFONE,
                u.LOGIN,
                u.ATIVO,
                u.PRIMEIRO_ACESSO,
                u.PERFIL_ID,
                p.NOME AS PERFIL_NOME
            FROM TB_USUARIO u
            JOIN TB_PERFIL p ON p.ID = u.PERFIL_ID
            WHERE ( ? IS NULL
                    OR UPPER(u.NOME)  LIKE ?
                    OR UPPER(u.LOGIN) LIKE ?
                    OR UPPER(u.EMAIL) LIKE ?
                  )
            ORDER BY u.NOME
        """;

        Object[] args = new Object[] { qLike, qLike, qLike, qLike };

        return jdbc.query(sql, args, (rs, rowNum) ->
                new UsuarioAdminView(
                        rs.getLong("ID"),
                        rs.getString("NOME"),
                        rs.getString("EMAIL"),
                        rs.getString("TELEFONE"),
                        rs.getString("LOGIN"),
                        rs.getString("ATIVO"),
                        rs.getString("PRIMEIRO_ACESSO"),
                        rs.getLong("PERFIL_ID"),
                        rs.getString("PERFIL_NOME")
                )
        );
    }

    // =========================
    // USUÁRIOS (CRIAR)
    // =========================

    @Transactional
    public Long criar(UsuarioCreateRequest req) {
        validarCreate(req);
        garantirPerfilExiste(req.perfilId());

        String senhaInicial = normalizaSenhaInicial(req.senhaInicial(), req.login());
        String hash = passwordEncoder.encode(senhaInicial);

        // ID via SEQ_USUARIO.NEXTVAL
        Long id = jdbc.queryForObject("SELECT SEQ_USUARIO.NEXTVAL FROM dual", Long.class);

        var sql = """
            INSERT INTO TB_USUARIO (
                ID, NOME, EMAIL, TELEFONE, LOGIN, SENHA_HASH,
                ATIVO, PRIMEIRO_ACESSO, PERFIL_ID, CREATED_AT
            ) VALUES (
                ?, ?, ?, ?, ?, ?,
                'S', 'S', ?, SYSTIMESTAMP
            )
        """;

        jdbc.update(sql,
                id,
                req.nome().trim(),
                req.email().trim(),
                emptyToNull(req.telefone()),
                req.login().trim(),
                hash,
                req.perfilId()
        );

        return id;
    }

    // =========================
    // USUÁRIOS (ATUALIZAR)
    // =========================

    @Transactional
    public void atualizar(Long id, UsuarioUpdateRequest req) {
        Objects.requireNonNull(id, "id é obrigatório");
        validarUpdate(req);
        garantirUsuarioExiste(id);

        if (req.perfilId() != null) {
            garantirPerfilExiste(req.perfilId());
        }

        var sql = """
            UPDATE TB_USUARIO
               SET NOME = ?,
                   EMAIL = ?,
                   TELEFONE = ?,
                   LOGIN = ?,
                   PERFIL_ID = ?,
                   ATIVO = COALESCE(?, ATIVO),
                   UPDATED_AT = SYSTIMESTAMP
             WHERE ID = ?
        """;

        jdbc.update(sql,
                req.nome().trim(),
                req.email().trim(),
                emptyToNull(req.telefone()),
                req.login().trim(),
                req.perfilId(),
                normalizaSN(req.ativo()),
                id
        );
    }

    // =========================
    // USUÁRIOS (ATIVAR / DESATIVAR)
    // =========================

    @Transactional
    public void ativar(Long id) {
        Objects.requireNonNull(id, "id é obrigatório");
        garantirUsuarioExiste(id);

        jdbc.update("""
            UPDATE TB_USUARIO
               SET ATIVO = 'S',
                   UPDATED_AT = SYSTIMESTAMP
             WHERE ID = ?
        """, id);
    }

    @Transactional
    public void desativar(Long id) {
        Objects.requireNonNull(id, "id é obrigatório");
        garantirUsuarioExiste(id);

        jdbc.update("""
            UPDATE TB_USUARIO
               SET ATIVO = 'N',
                   UPDATED_AT = SYSTIMESTAMP
             WHERE ID = ?
        """, id);
    }

    // =========================
    // USUÁRIOS (RESET SENHA)
    // =========================

    /**
     * Reseta senha e marca PRIMEIRO_ACESSO = 'S'
     */
    @Transactional
    public void resetSenha(Long id, String novaSenha) {
        Objects.requireNonNull(id, "id é obrigatório");
        garantirUsuarioExiste(id);

        String senha = (novaSenha == null || novaSenha.trim().isEmpty())
                ? "123456" // padrão institucional (podemos mudar depois)
                : novaSenha.trim();

        String hash = passwordEncoder.encode(senha);

        jdbc.update("""
            UPDATE TB_USUARIO
               SET SENHA_HASH = ?,
                   PRIMEIRO_ACESSO = 'S',
                   UPDATED_AT = SYSTIMESTAMP
             WHERE ID = ?
        """, hash, id);
    }

    // =========================
    // VALIDACOES / HELPERS
    // =========================

    private void validarCreate(UsuarioCreateRequest req) {
        if (req == null) throw new IllegalArgumentException("Payload é obrigatório.");
        if (isBlank(req.nome())) throw new IllegalArgumentException("Campo 'nome' é obrigatório.");
        if (isBlank(req.email())) throw new IllegalArgumentException("Campo 'email' é obrigatório.");
        if (isBlank(req.login())) throw new IllegalArgumentException("Campo 'login' é obrigatório.");
        if (req.perfilId() == null) throw new IllegalArgumentException("Campo 'perfilId' é obrigatório.");
    }

    private void validarUpdate(UsuarioUpdateRequest req) {
        if (req == null) throw new IllegalArgumentException("Payload é obrigatório.");
        if (isBlank(req.nome())) throw new IllegalArgumentException("Campo 'nome' é obrigatório.");
        if (isBlank(req.email())) throw new IllegalArgumentException("Campo 'email' é obrigatório.");
        if (isBlank(req.login())) throw new IllegalArgumentException("Campo 'login' é obrigatório.");
        if (req.perfilId() == null) throw new IllegalArgumentException("Campo 'perfilId' é obrigatório.");
        if (req.ativo() != null && normalizaSN(req.ativo()) == null) {
            throw new IllegalArgumentException("Campo 'ativo' deve ser 'S' ou 'N' (ou omitido).");
        }
    }

    private void garantirPerfilExiste(Long perfilId) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(1)
            FROM TB_PERFIL
            WHERE ID = ?
        """, Integer.class, perfilId);

        if (count == null || count == 0) {
            throw new IllegalArgumentException("Perfil não encontrado: " + perfilId);
        }
    }

    private void garantirUsuarioExiste(Long id) {
        Integer count = jdbc.queryForObject("""
            SELECT COUNT(1)
            FROM TB_USUARIO
            WHERE ID = ?
        """, Integer.class, id);

        if (count == null || count == 0) {
            throw new IllegalArgumentException("Usuário não encontrado: " + id);
        }
    }

    private String normalizaSenhaInicial(String senhaInicial, String login) {
        if (senhaInicial != null && !senhaInicial.trim().isEmpty()) {
            return senhaInicial.trim();
        }
        // padrão simples: login + "@123" (podemos ajustar)
        return login.trim() + "@123";
    }

    private String normalizaSN(String v) {
        if (v == null) return null;
        String x = v.trim().toUpperCase();
        if ("S".equals(x)) return "S";
        if ("N".equals(x)) return "N";
        return null;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private String emptyToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
