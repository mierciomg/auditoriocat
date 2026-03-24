package br.gov.cbmes.auditorio.reservas.checklist.template.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "TB_CHECKLIST_QUESTION")
public class ChecklistQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_CHECKLIST_QUESTION_GEN")
    @SequenceGenerator(name = "SEQ_CHECKLIST_QUESTION_GEN", sequenceName = "SEQ_CHECKLIST_QUESTION", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "TEMPLATE_ID", nullable = false)
    private ChecklistTemplate template;

    @NotBlank
    @Column(name = "TEXTO", nullable = false, length = 300)
    private String texto;

    @Column(name = "DICA", length = 300)
    private String dica;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "TIPO_RESPOSTA", nullable = false, length = 30)
    private TipoRespostaChecklist tipoResposta;

    @NotBlank
    @Pattern(regexp = "S|N", message = "obrigatoria deve ser 'S' ou 'N'")
    @Column(name = "OBRIGATORIA", nullable = false, length = 1)
    private String obrigatoria = "N";

    @NotNull
    @Column(name = "ORDEM", nullable = false)
    private Integer ordem = 0;

    @NotBlank
    @Pattern(regexp = "S|N", message = "ativo deve ser 'S' ou 'N'")
    @Column(name = "ATIVO", nullable = false, length = 1)
    private String ativo = "S";

    @OneToMany(mappedBy = "pergunta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordem ASC, id ASC")
    private java.util.List<ChecklistOption> opcoes = new java.util.ArrayList<>();

    public ChecklistQuestion() {}

    public Long getId() { return id; }

    public ChecklistTemplate getTemplate() { return template; }
    public void setTemplate(ChecklistTemplate template) { this.template = template; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public String getDica() { return dica; }
    public void setDica(String dica) { this.dica = dica; }

    public TipoRespostaChecklist getTipoResposta() { return tipoResposta; }
    public void setTipoResposta(TipoRespostaChecklist tipoResposta) { this.tipoResposta = tipoResposta; }

    public String getObrigatoria() { return obrigatoria; }
    public void setObrigatoria(String obrigatoria) { this.obrigatoria = obrigatoria; }

    public Integer getOrdem() { return ordem; }
    public void setOrdem(Integer ordem) { this.ordem = ordem; }

    public String getAtivo() { return ativo; }
    public void setAtivo(String ativo) { this.ativo = ativo; }

    public java.util.List<ChecklistOption> getOpcoes() { return opcoes; }
    public void setOpcoes(java.util.List<ChecklistOption> opcoes) { this.opcoes = opcoes; }
}
