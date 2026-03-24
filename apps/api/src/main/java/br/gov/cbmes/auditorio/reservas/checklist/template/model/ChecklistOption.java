package br.gov.cbmes.auditorio.reservas.checklist.template.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "TB_CHECKLIST_OPTION")
public class ChecklistOption {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "SEQ_CHECKLIST_OPTION_GEN")
    @SequenceGenerator(name = "SEQ_CHECKLIST_OPTION_GEN", sequenceName = "SEQ_CHECKLIST_OPTION", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "QUESTION_ID", nullable = false)
    private ChecklistQuestion pergunta;

    @NotBlank
    @Column(name = "TEXTO", nullable = false, length = 120)
    private String texto;

    @NotBlank
    @Column(name = "VALOR", nullable = false, length = 60)
    private String valor;

    @NotNull
    @Column(name = "ORDEM", nullable = false)
    private Integer ordem = 0;

    @NotBlank
    @Pattern(regexp = "S|N", message = "ativo deve ser 'S' ou 'N'")
    @Column(name = "ATIVO", nullable = false, length = 1)
    private String ativo = "S";

    public ChecklistOption() {}

    public Long getId() { return id; }

    public ChecklistQuestion getPergunta() { return pergunta; }
    public void setPergunta(ChecklistQuestion pergunta) { this.pergunta = pergunta; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public String getValor() { return valor; }
    public void setValor(String valor) { this.valor = valor; }

    public Integer getOrdem() { return ordem; }
    public void setOrdem(Integer ordem) { this.ordem = ordem; }

    public String getAtivo() { return ativo; }
    public void setAtivo(String ativo) { this.ativo = ativo; }
}
