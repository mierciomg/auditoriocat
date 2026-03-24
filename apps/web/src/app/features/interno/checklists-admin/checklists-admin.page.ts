import { CommonModule } from '@angular/common';
import { HttpClient, HttpClientModule, HttpParams } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

type TipoChecklist = 'CHECKIN' | 'CHECKOUT';
type TipoRespostaUi = 'TEXTO' | 'SIM_NAO' | 'CHECKBOX';
type TipoRespostaApi = 'TEXTO' | 'SIM_NAO' | 'MULTIPLA_ESCOLHA';

interface ChecklistTemplate {
  id: number;
  tipoChecklist: TipoChecklist;
  titulo: string;
  descricao?: string | null;
  ativo?: string | null;
  createdAt?: string | null;
}

interface ChecklistQuestionApi {
  id: number;
  texto: string;
  dica?: string | null;
  tipoResposta: TipoRespostaApi;
  obrigatoria?: string | null;
  ordem?: number | null;
  ativo?: string | null;
}

interface ChecklistQuestion extends Omit<ChecklistQuestionApi, 'tipoResposta'> {
  tipoResposta: TipoRespostaUi;
}

interface ChecklistOption {
  id: number;
  valor: string;
  texto: string;
  ordem?: number | null;
  ativo?: string | null;
}

@Component({
  standalone: true,
  selector: 'app-checklists-admin-page',
  imports: [CommonModule, FormsModule, HttpClientModule],
  templateUrl: './checklists-admin.page.html',
})
export class ChecklistsAdminPage {
  private http = inject(HttpClient);

  tipo = signal<TipoChecklist>('CHECKIN');
  templates = signal<ChecklistTemplate[]>([]);
  loadingTemplates = signal(false);
  selectedTemplate = signal<ChecklistTemplate | null>(null);
  perguntas = signal<ChecklistQuestion[]>([]);
  loadingPerguntas = signal(false);
  opcoesPorPergunta = signal<Map<number, ChecklistOption[]>>(new Map());
  loadingOpcoesId = signal<number | null>(null);
  error = signal<string | null>(null);

  templateModalOpen = signal(false);
  templateModalMode = signal<'create' | 'edit'>('create');
  templateEditingId = signal<number | null>(null);

  perguntaModalOpen = signal(false);
  perguntaModalMode = signal<'create' | 'edit'>('create');
  perguntaEditingId = signal<number | null>(null);

  opcaoModalOpen = signal(false);
  opcaoModalMode = signal<'create' | 'edit'>('create');
  opcaoPerguntaId = signal<number | null>(null);
  opcaoEditingId = signal<number | null>(null);

  templateForm: Partial<ChecklistTemplate> = {
    tipoChecklist: 'CHECKIN',
    titulo: '',
    descricao: '',
    ativo: 'N',
  };

  perguntaForm: Partial<ChecklistQuestion> = {
    texto: '',
    dica: '',
    tipoResposta: 'TEXTO',
    obrigatoria: 'N',
    ordem: 1,
    ativo: 'S',
  };

  opcaoForm: Partial<ChecklistOption> = {
    texto: '',
    valor: '',
    ordem: 1,
    ativo: 'S',
  };

  constructor() {
    this.reload();
  }

  tabClass(t: TipoChecklist) {
    return (
      'px-3 py-2 rounded-lg text-sm font-semibold transition-colors ' +
      (this.tipo() === t
        ? 'bg-slate-900 text-white'
        : 'bg-white border hover:bg-slate-100 text-slate-800')
    );
  }

  setTipo(t: TipoChecklist) {
    this.tipo.set(t);
    this.selectedTemplate.set(null);
    this.perguntas.set([]);
    this.opcoesPorPergunta.set(new Map());
    this.reloadTemplates();
  }

  reload() {
    this.error.set(null);
    this.selectedTemplate.set(null);
    this.perguntas.set([]);
    this.opcoesPorPergunta.set(new Map());
    this.reloadTemplates();
  }

  reloadTemplates() {
    this.error.set(null);
    this.loadingTemplates.set(true);
    const params = new HttpParams().set('tipo', this.tipo());

    this.http.get<ChecklistTemplate[]>('/api/checklists/templates', { params }).subscribe({
      next: (list) => {
        this.templates.set(list ?? []);
        this.loadingTemplates.set(false);
      },
      error: (err) => {
        this.loadingTemplates.set(false);
        this.error.set(this.humanError(err, 'Falha ao carregar templates.'));
      },
    });
  }

  selectTemplate(t: ChecklistTemplate) {
    this.selectedTemplate.set(t);
    this.loadPerguntas(t.id);
  }

  ativarTemplate(t: ChecklistTemplate) {
    this.error.set(null);
    this.http.post<void>(`/api/checklists/templates/${t.id}/ativar`, {}).subscribe({
      next: () => this.reloadTemplates(),
      error: (err) => this.error.set(this.humanError(err, 'Falha ao ativar template.')),
    });
  }

  loadPerguntas(templateId: number) {
    this.error.set(null);
    this.loadingPerguntas.set(true);
    this.opcoesPorPergunta.set(new Map());

    this.http.get<ChecklistQuestionApi[]>(`/api/checklists/templates/${templateId}/perguntas`).subscribe({
      next: (list) => {
        const normalized = (list ?? []).map((item) => ({
          ...item,
          tipoResposta: this.fromApiTipo(item.tipoResposta),
        }));
        this.perguntas.set(normalized);
        this.loadingPerguntas.set(false);

        normalized.filter((p) => this.perguntaUsaOpcoes(p)).forEach((p) => this.loadOpcoes(p.id));
      },
      error: (err) => {
        this.loadingPerguntas.set(false);
        this.error.set(this.humanError(err, 'Falha ao carregar perguntas.'));
      },
    });
  }

  loadOpcoes(perguntaId: number) {
    this.loadingOpcoesId.set(perguntaId);
    this.http.get<ChecklistOption[]>(`/api/checklists/perguntas/${perguntaId}/opcoes`).subscribe({
      next: (list) => {
        const map = new Map(this.opcoesPorPergunta());
        map.set(perguntaId, list ?? []);
        this.opcoesPorPergunta.set(map);
        this.loadingOpcoesId.set(null);
      },
      error: () => this.loadingOpcoesId.set(null),
    });
  }

  openTemplateModal(mode: 'create' | 'edit', t?: ChecklistTemplate) {
    this.templateModalMode.set(mode);

    if (mode === 'create') {
      this.templateEditingId.set(null);
      this.templateForm = { tipoChecklist: this.tipo(), titulo: '', descricao: '', ativo: 'N' };
    } else {
      this.templateEditingId.set(t!.id);
      this.templateForm = {
        tipoChecklist: t!.tipoChecklist,
        titulo: t!.titulo,
        descricao: t!.descricao ?? '',
        ativo: t!.ativo ?? 'N',
      };
    }

    this.templateModalOpen.set(true);
  }

  closeTemplateModal() {
    this.templateModalOpen.set(false);
  }

  saveTemplate() {
    this.error.set(null);

    const payload = {
      tipoChecklist: this.templateForm.tipoChecklist,
      titulo: (this.templateForm.titulo ?? '').trim(),
      descricao: this.templateForm.descricao ?? '',
      ativo: this.templateForm.ativo ?? 'N',
    };

    if (!payload.tipoChecklist || !payload.titulo) {
      this.error.set('Informe o tipo e o titulo do template.');
      return;
    }

    const mode = this.templateModalMode();
    const id = this.templateEditingId();

    if (mode === 'create') {
      this.http.post<ChecklistTemplate>('/api/checklists/templates', payload).subscribe({
        next: () => {
          this.closeTemplateModal();
          this.reloadTemplates();
        },
        error: (err) => this.error.set(this.humanError(err, 'Falha ao criar template.')),
      });
    } else {
      this.http.put<ChecklistTemplate>(`/api/checklists/templates/${id}`, payload).subscribe({
        next: () => {
          this.closeTemplateModal();
          this.reloadTemplates();
        },
        error: (err) => this.error.set(this.humanError(err, 'Falha ao atualizar template.')),
      });
    }
  }

  openPerguntaModal(mode: 'create' | 'edit', p?: ChecklistQuestion) {
    if (!this.selectedTemplate()) {
      return;
    }

    this.perguntaModalMode.set(mode);

    if (mode === 'create') {
      this.perguntaEditingId.set(null);
      this.perguntaForm = {
        texto: '',
        dica: '',
        tipoResposta: 'TEXTO',
        obrigatoria: 'N',
        ordem: (this.perguntas().length || 0) + 1,
        ativo: 'S',
      };
    } else {
      this.perguntaEditingId.set(p!.id);
      this.perguntaForm = {
        texto: p!.texto,
        dica: p!.dica ?? '',
        tipoResposta: p!.tipoResposta,
        obrigatoria: p!.obrigatoria ?? 'N',
        ordem: p!.ordem ?? 1,
        ativo: p!.ativo ?? 'S',
      };
    }

    this.perguntaModalOpen.set(true);
  }

  closePerguntaModal() {
    this.perguntaModalOpen.set(false);
  }

  savePergunta() {
    this.error.set(null);
    const template = this.selectedTemplate();
    if (!template) {
      return;
    }

    const payload = {
      texto: (this.perguntaForm.texto ?? '').trim(),
      dica: this.perguntaForm.dica ?? '',
      tipoResposta: this.toApiTipo(this.perguntaForm.tipoResposta ?? 'TEXTO'),
      obrigatoria: this.perguntaForm.obrigatoria ?? 'N',
      ordem: Number(this.perguntaForm.ordem ?? 1),
      ativo: this.perguntaForm.ativo ?? 'S',
    };

    if (!payload.texto || !payload.tipoResposta) {
      this.error.set('Informe o texto e o tipo de resposta da pergunta.');
      return;
    }

    const mode = this.perguntaModalMode();
    const id = this.perguntaEditingId();

    if (mode === 'create') {
      this.http.post<ChecklistQuestionApi>(`/api/checklists/templates/${template.id}/perguntas`, payload).subscribe({
        next: () => {
          this.closePerguntaModal();
          this.loadPerguntas(template.id);
        },
        error: (err) => this.error.set(this.humanError(err, 'Falha ao criar pergunta.')),
      });
    } else {
      this.http.put<ChecklistQuestionApi>(`/api/checklists/perguntas/${id}`, payload).subscribe({
        next: () => {
          this.closePerguntaModal();
          this.loadPerguntas(template.id);
        },
        error: (err) => this.error.set(this.humanError(err, 'Falha ao atualizar pergunta.')),
      });
    }
  }

  deletePergunta(p: ChecklistQuestion) {
    const template = this.selectedTemplate();
    if (!template || !confirm('Confirma excluir esta pergunta?')) {
      return;
    }

    this.error.set(null);
    this.http.delete<void>(`/api/checklists/perguntas/${p.id}`).subscribe({
      next: () => this.loadPerguntas(template.id),
      error: (err) => this.error.set(this.humanError(err, 'Falha ao excluir pergunta.')),
    });
  }

  openOpcaoModal(mode: 'create' | 'edit', pergunta: ChecklistQuestion, opcao?: ChecklistOption) {
    this.opcaoModalMode.set(mode);
    this.opcaoPerguntaId.set(pergunta.id);

    if (mode === 'create') {
      this.opcaoEditingId.set(null);
      this.opcaoForm = {
        texto: '',
        valor: '',
        ordem: ((this.opcoesPorPergunta().get(pergunta.id) || []).length || 0) + 1,
        ativo: 'S',
      };
    } else {
      this.opcaoEditingId.set(opcao!.id);
      this.opcaoForm = {
        texto: opcao!.texto,
        valor: opcao!.valor,
        ordem: opcao!.ordem ?? 1,
        ativo: opcao!.ativo ?? 'S',
      };
    }

    this.opcaoModalOpen.set(true);
  }

  closeOpcaoModal() {
    this.opcaoModalOpen.set(false);
  }

  saveOpcao() {
    this.error.set(null);
    const perguntaId = this.opcaoPerguntaId();
    if (!perguntaId) {
      return;
    }

    const texto = (this.opcaoForm.texto ?? '').trim();
    const valor = ((this.opcaoForm.valor ?? '').trim() || this.slugify(texto)).toUpperCase();
    const payload = {
      texto,
      valor,
      ordem: Number(this.opcaoForm.ordem ?? 1),
      ativo: this.opcaoForm.ativo ?? 'S',
    };

    if (!payload.texto || !payload.valor) {
      this.error.set('Informe ao menos o texto da opcao.');
      return;
    }

    const mode = this.opcaoModalMode();
    const id = this.opcaoEditingId();

    if (mode === 'create') {
      this.http.post<ChecklistOption>(`/api/checklists/perguntas/${perguntaId}/opcoes`, payload).subscribe({
        next: () => {
          this.closeOpcaoModal();
          this.loadOpcoes(perguntaId);
        },
        error: (err) => this.error.set(this.humanError(err, 'Falha ao criar opcao.')),
      });
    } else {
      this.http.put<ChecklistOption>(`/api/checklists/opcoes/${id}`, payload).subscribe({
        next: () => {
          this.closeOpcaoModal();
          this.loadOpcoes(perguntaId);
        },
        error: (err) => this.error.set(this.humanError(err, 'Falha ao atualizar opcao.')),
      });
    }
  }

  deleteOpcao(pergunta: ChecklistQuestion, opcao: ChecklistOption) {
    if (!confirm('Confirma excluir esta opcao?')) {
      return;
    }

    this.error.set(null);
    this.http.delete<void>(`/api/checklists/opcoes/${opcao.id}`).subscribe({
      next: () => this.loadOpcoes(pergunta.id),
      error: (err) => this.error.set(this.humanError(err, 'Falha ao excluir opcao.')),
    });
  }

  trackById(_: number, item: { id?: number | null }) {
    return item?.id;
  }

  perguntaUsaOpcoes(p: ChecklistQuestion) {
    return p.tipoResposta === 'CHECKBOX';
  }

  tipoRespostaLabel(tipo: TipoRespostaUi) {
    return {
      TEXTO: 'Texto livre',
      SIM_NAO: 'Sim / Nao',
      CHECKBOX: 'Multipla escolha',
    }[tipo];
  }

  private fromApiTipo(tipo: TipoRespostaApi): TipoRespostaUi {
    return tipo === 'MULTIPLA_ESCOLHA' ? 'CHECKBOX' : tipo;
  }

  private toApiTipo(tipo: TipoRespostaUi): TipoRespostaApi {
    return tipo === 'CHECKBOX' ? 'MULTIPLA_ESCOLHA' : tipo;
  }

  private slugify(texto: string) {
    return texto
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-zA-Z0-9]+/g, '_')
      .replace(/^_+|_+$/g, '')
      .toUpperCase();
  }

  private humanError(err: any, fallback: string) {
    const msg = err?.error?.message || err?.error?.error || err?.message || fallback;
    return String(msg);
  }
}
