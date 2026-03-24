package br.gov.cbmes.auditorio.termo.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "TERMO_CONSENTIMENTO")
public class TermoConsentimento {

    @Id
    @Column(name = "ID")
    private Long id;

    @Column(name = "TITULO", nullable = false, length = 255)
    private String titulo;

    @Lob
    @Column(name = "CONTEUDO", nullable = false)
    private String conteudo;

    @Column(name = "VERSAO", nullable = false, length = 50)
    private String versao;

    @Column(name = "ATIVO", nullable = false)
    private Integer ativo; // 0/1

    @Column(name = "CRIADO_EM", nullable = false)
    private OffsetDateTime criadoEm;

    @PrePersist
    void prePersist() {
        if (this.criadoEm == null) {
            this.criadoEm = OffsetDateTime.now();
        }
        if (this.ativo == null) {
            this.ativo = 0;
        }
    }

    // Helpers (opcional, mas útil no service)
    public boolean isAtivo() {
        return Integer.valueOf(1).equals(this.ativo);
    }

    // Getters / Setters
    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getConteudo() { return conteudo; }
    public String getVersao() { return versao; }
    public Integer getAtivo() { return ativo; }
    public OffsetDateTime getCriadoEm() { return criadoEm; }

    public void setId(Long id) { this.id = id; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public void setConteudo(String conteudo) { this.conteudo = conteudo; }
    public void setVersao(String versao) { this.versao = versao; }
    public void setAtivo(Integer ativo) { this.ativo = ativo; }
    public void setCriadoEm(OffsetDateTime criadoEm) { this.criadoEm = criadoEm; }
}
