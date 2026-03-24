package br.gov.cbmes.auditorio.reservas;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Lob;

@Entity
@Table(name = "TB_RESERVA")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_RESERVA_GEN")
    @SequenceGenerator(name = "SEQ_RESERVA_GEN", sequenceName = "SEQ_RESERVA", allocationSize = 1)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "TIPO_SOLICITACAO", nullable = false, length = 10)
    private TipoSolicitacao tipoSolicitacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", nullable = false, length = 20)
    private StatusReserva status;

    @Column(name = "INSTITUICAO", length = 200)
    private String instituicao;

    @Column(name = "RESPONSAVEL", nullable = false, length = 150)
    private String responsavel;

    @Column(name = "EMAIL", nullable = false, length = 160)
    private String email;

    @Column(name = "TELEFONE", length = 30)
    private String telefone;

    @Column(name = "FINALIDADE", nullable = false, length = 400)
    private String finalidade;

    @Column(name = "DATA_EVENTO", nullable = false)
    private LocalDate dataEvento;

    @Column(name = "DATA_FIM")
    private LocalDate dataFim;

    @Enumerated(EnumType.STRING)
    @Column(name = "PERIODO", nullable = false, length = 20)
    private Periodo periodo;

    @Column(name = "OBSERVACOES")
    private String observacoes;

    @Column(name = "ANEXO_NOME", length = 255)
    private String anexoNome;

    @Column(name = "ANEXO_PATH", length = 1000)
    private String anexoPath;

    @Column(name = "ANEXO_CONTENT_TYPE", length = 120)
    private String anexoContentType;

    @Column(name = "TERMO_ID", nullable = false)
    private Long termoId;

    @Column(name = "TERMO_VERSAO", nullable = false, length = 50)
    private String termoVersao;

    @Column(name = "TERMO_ACEITO_EM", nullable = false)
    private OffsetDateTime termoAceitoEm;

    @Column(name = "DATA_DECISAO")
    private LocalDateTime dataDecisao;

    @Column(name = "JUSTIFICATIVA", length = 1000)
    private String justificativa;

    @Column(name = "DECIDIDO_POR", length = 150)
    private String decididoPor;

    @Column(name = "ID_LEGADO")
    private Long idLegado;

    @Column(name = "CREATED_AT", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "UPDATED_AT", insertable = false)
    private OffsetDateTime updatedAt;

    // =====================================================
    // TOKENS CHECK-IN / CHECK-OUT (gerados na aprovação)
    // =====================================================

    @Column(name = "CHECKIN_TOKEN", length = 36)
    private String checkinToken;

    @Column(name = "CHECKOUT_TOKEN", length = 36)
    private String checkoutToken;

    @Column(name = "CHECKIN_TOKEN_GERADO_EM")
    private OffsetDateTime checkinTokenGeradoEm;

    @Column(name = "CHECKOUT_TOKEN_GERADO_EM")
    private OffsetDateTime checkoutTokenGeradoEm;

    // =====================================================
    // CHECKLIST (respostas do check-in / check-out)
    // =====================================================

    @Column(name = "CHECKIN_REALIZADO_EM")
    private OffsetDateTime checkinRealizadoEm;

    @Column(name = "CHECKOUT_REALIZADO_EM")
    private OffsetDateTime checkoutRealizadoEm;

    @Column(name = "CHECKIN_REALIZADO_POR", length = 160)
    private String checkinRealizadoPor;

    @Column(name = "CHECKOUT_REALIZADO_POR", length = 160)
    private String checkoutRealizadoPor;

    @Lob
    @Column(name = "checkin_respostas_json")
    private String checkinRespostasJson;

    @Lob
    @Column(name = "checkout_respostas_json")
    private String checkoutRespostasJson;

    // ==========================
    // GETTERS / SETTERS
    // ==========================

    public Long getId() { return id; }

    public TipoSolicitacao getTipoSolicitacao() { return tipoSolicitacao; }
    public void setTipoSolicitacao(TipoSolicitacao tipoSolicitacao) { this.tipoSolicitacao = tipoSolicitacao; }

    public StatusReserva getStatus() { return status; }
    public void setStatus(StatusReserva status) { this.status = status; }

    public String getInstituicao() { return instituicao; }
    public void setInstituicao(String instituicao) { this.instituicao = instituicao; }

    public String getResponsavel() { return responsavel; }
    public void setResponsavel(String responsavel) { this.responsavel = responsavel; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public String getFinalidade() { return finalidade; }
    public void setFinalidade(String finalidade) { this.finalidade = finalidade; }

    public LocalDate getDataEvento() { return dataEvento; }
    public void setDataEvento(LocalDate dataEvento) { this.dataEvento = dataEvento; }

    public LocalDate getDataFim() { return dataFim; }
    public void setDataFim(LocalDate dataFim) { this.dataFim = dataFim; }

    public Periodo getPeriodo() { return periodo; }
    public void setPeriodo(Periodo periodo) { this.periodo = periodo; }

    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public String getAnexoNome() { return anexoNome; }
    public void setAnexoNome(String anexoNome) { this.anexoNome = anexoNome; }

    public String getAnexoPath() { return anexoPath; }
    public void setAnexoPath(String anexoPath) { this.anexoPath = anexoPath; }

    public String getAnexoContentType() { return anexoContentType; }
    public void setAnexoContentType(String anexoContentType) { this.anexoContentType = anexoContentType; }

    public Long getTermoId() { return termoId; }
    public void setTermoId(Long termoId) { this.termoId = termoId; }

    public String getTermoVersao() { return termoVersao; }
    public void setTermoVersao(String termoVersao) { this.termoVersao = termoVersao; }

    public OffsetDateTime getTermoAceitoEm() { return termoAceitoEm; }
    public void setTermoAceitoEm(OffsetDateTime termoAceitoEm) { this.termoAceitoEm = termoAceitoEm; }

    public LocalDateTime getDataDecisao() { return dataDecisao; }
    public void setDataDecisao(LocalDateTime dataDecisao) { this.dataDecisao = dataDecisao; }

    public String getJustificativa() { return justificativa; }
    public void setJustificativa(String justificativa) { this.justificativa = justificativa; }

    public String getDecididoPor() { return decididoPor; }
    public void setDecididoPor(String decididoPor) { this.decididoPor = decididoPor; }

    public Long getIdLegado() { return idLegado; }
    public void setIdLegado(Long idLegado) { this.idLegado = idLegado; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    // ===== tokens =====

    public String getCheckinToken() { return checkinToken; }
    public void setCheckinToken(String checkinToken) { this.checkinToken = checkinToken; }

    public String getCheckoutToken() { return checkoutToken; }
    public void setCheckoutToken(String checkoutToken) { this.checkoutToken = checkoutToken; }

    public OffsetDateTime getCheckinTokenGeradoEm() { return checkinTokenGeradoEm; }
    public void setCheckinTokenGeradoEm(OffsetDateTime checkinTokenGeradoEm) { this.checkinTokenGeradoEm = checkinTokenGeradoEm; }

    public OffsetDateTime getCheckoutTokenGeradoEm() { return checkoutTokenGeradoEm; }
    public void setCheckoutTokenGeradoEm(OffsetDateTime checkoutTokenGeradoEm) { this.checkoutTokenGeradoEm = checkoutTokenGeradoEm;}

    // ===== checklist =====

    public OffsetDateTime getCheckinRealizadoEm() { return checkinRealizadoEm; }
    public void setCheckinRealizadoEm(OffsetDateTime checkinRealizadoEm) { this.checkinRealizadoEm = checkinRealizadoEm; }

    public OffsetDateTime getCheckoutRealizadoEm() { return checkoutRealizadoEm; }
    public void setCheckoutRealizadoEm(OffsetDateTime checkoutRealizadoEm) { this.checkoutRealizadoEm = checkoutRealizadoEm; }

    public String getCheckinRealizadoPor() { return checkinRealizadoPor; }
    public void setCheckinRealizadoPor(String checkinRealizadoPor) { this.checkinRealizadoPor = checkinRealizadoPor; }

    public String getCheckoutRealizadoPor() { return checkoutRealizadoPor; }
    public void setCheckoutRealizadoPor(String checkoutRealizadoPor) { this.checkoutRealizadoPor = checkoutRealizadoPor; }

    public String getCheckinRespostasJson() { return checkinRespostasJson; }
    public void setCheckinRespostasJson(String checkinRespostasJson) { this.checkinRespostasJson = checkinRespostasJson; }

    public String getCheckoutRespostasJson() { return checkoutRespostasJson; }
    public void setCheckoutRespostasJson(String checkoutRespostasJson) { this.checkoutRespostasJson = checkoutRespostasJson; }
}
