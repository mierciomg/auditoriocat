package br.gov.cbmes.auditorio.reservas.checklist.template.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "TB_CHECKLIST_TEMPLATE")
public class ChecklistTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_CHECKLIST_TEMPLATE_GEN")
    @SequenceGenerator(name = "SEQ_CHECKLIST_TEMPLATE_GEN", sequenceName = "SEQ_CHECKLIST_TEMPLATE", allocationSize = 1)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "TIPO_CHECKLIST", nullable = false, length = 10)
    private TipoChecklist tipoChecklist; // CHECKIN / CHECKOUT

    @Column(name = "TITULO", nullable = false, length = 120)
    private String titulo;

    @Column(name = "DESCRICAO", length = 500)
    private String descricao;

    @Column(name = "ATIVO", nullable = false, length = 1)
    private String ativo = "N"; // 'S'/'N'

    @Column(name = "CREATED_AT", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "UPDATED_AT", insertable = false)
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem ASC, id ASC")
    private List<ChecklistQuestion> perguntas = new ArrayList<>();

    public Long getId() { return id; }

    public TipoChecklist getTipoChecklist() { return tipoChecklist; }
    public void setTipoChecklist(TipoChecklist tipoChecklist) { this.tipoChecklist = tipoChecklist; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }

    public String getAtivo() { return ativo; }
    public void setAtivo(String ativo) { this.ativo = ativo; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    public List<ChecklistQuestion> getPerguntas() { return perguntas; }
    public void setPerguntas(List<ChecklistQuestion> perguntas) { this.perguntas = perguntas; }
}
