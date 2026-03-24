import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

import {
TermoConsentimentoService,
TermoConsentimento,
TermoConsentimentoCreatePayload,
TermoConsentimentoUpdatePayload,
} from '../../../core/services/termo-consentimento.service';

type ModalModo = 'CRIAR' | 'EDITAR';

@Component({
selector: 'app-termos-consentimento-lista',
standalone: true,
imports: [CommonModule, FormsModule],
templateUrl: './termos-consentimento-lista.html',
})
export class TermosConsentimentoLista implements OnInit {
termos: TermoConsentimento[] = [];
carregando = false;
erro: string | null = null;

// modal
  modalAberto = false;
modo: ModalModo = 'CRIAR';
processando = false;
erroModal: string | null = null;

// form
  formId: number | null = null;
formTitulo = '';
formVersao = '';
formConteudo = '';

// seleção
  termoSelecionado: TermoConsentimento | null = null;

// UI
  filtro = '';

constructor(private service: TermoConsentimentoService) {}

ngOnInit(): void {
this.carregar();
}

carregar(): void {
this.carregando = true;
this.erro = null;

this.service.listar().subscribe({
next: (data) => {
const lista = data || [];

// Ordena: ATIVO primeiro, depois mais recente
        this.termos = lista.sort((a, b) => {
const aAt = a.ativo === 1 ? 1 : 0;
const bAt = b.ativo === 1 ? 1 : 0;

if (aAt !== bAt) return bAt - aAt;

const da = a.criadoEm ? new Date(a.criadoEm).getTime() : 0;
const db = b.criadoEm ? new Date(b.criadoEm).getTime() : 0;
return db - da;
});

this.carregando = false;
},
error: (err) => {
console.error(err);
this.erro = 'Erro ao carregar termos de consentimento.';
this.carregando = false;
},
});
}

// =========================
  // Modal
  // =========================

  abrirCriar(): void {
this.modo = 'CRIAR';
this.termoSelecionado = null;

this.formId = null;
this.formTitulo = '';
this.formVersao = '';
this.formConteudo = '';

this.erroModal = null;
this.processando = false;
this.modalAberto = true;
}

abrirEditar(t: TermoConsentimento): void {
this.modo = 'EDITAR';
this.termoSelecionado = t;

this.formId = typeof t.id === 'number' ? t.id : null;
this.formTitulo = t.titulo || '';
this.formVersao = t.versao || '';
this.formConteudo = t.conteudo || '';

this.erroModal = null;
this.processando = false;
this.modalAberto = true;
}

fecharModal(): void {
if (this.processando) return;
this.modalAberto = false;
this.erroModal = null;
this.processando = false;
}

salvar(): void {
if (this.processando) return;

const titulo = (this.formTitulo || '').trim();
const versao = (this.formVersao || '').trim();
const conteudo = (this.formConteudo || '').trim();

if (!titulo || !versao || !conteudo) {
this.erroModal = 'Preencha Título, Versão e Conteúdo.';
return;
}

// IMPORTANTÍSSIMO: sua entity TermoConsentimento não gera ID automaticamente.
    // Então, no CRIAR, exigimos id.
    if (this.modo === 'CRIAR') {
if (this.formId === null || Number.isNaN(this.formId)) {
this.erroModal = 'Informe um ID numérico (o banco não está gerando automaticamente).';
return;
}
}

this.processando = true;
this.erroModal = null;

if (this.modo === 'CRIAR') {
const payload: TermoConsentimentoCreatePayload = {
id: this.formId!,
titulo,
versao,
conteudo,
};

this.service.criar(payload).subscribe({
next: () => {
this.processando = false;
this.fecharModal();
this.carregar();
},
error: (err) => {
console.error(err);
this.processando = false;
this.erroModal = this.parseErro(err, 'Erro ao criar termo.');
},
});

return;
}

// EDITAR
    const id = this.termoSelecionado?.id;
if (typeof id !== 'number' || Number.isNaN(id)) {
this.processando = false;
this.erroModal = 'Termo inválido (ID não encontrado).';
return;
}

const payload: TermoConsentimentoUpdatePayload = {
titulo,
versao,
conteudo,
};

this.service.atualizar(id, payload).subscribe({
next: () => {
this.processando = false;
this.fecharModal();
this.carregar();
},
error: (err) => {
console.error(err);
this.processando = false;
this.erroModal = this.parseErro(err, 'Erro ao atualizar termo.');
},
});
}

// =========================
  // Ações
  // =========================

  ativar(t: TermoConsentimento): void {
const id = t?.id;
if (typeof id !== 'number' || Number.isNaN(id)) return;
if (t.ativo === 1) return;

const ok = confirm(
`Confirmar ativação do termo ${id}?\n\nRegra: ao ativar este termo, todos os demais serão desativados.`
);
if (!ok) return;

this.carregando = true;

this.service.ativar(id).subscribe({
next: () => this.carregar(),
error: (err) => {
console.error(err);
this.carregando = false;
alert(this.parseErro(err, 'Erro ao ativar termo.'));
},
});
}

excluir(t: TermoConsentimento): void {
const id = t?.id;
if (typeof id !== 'number' || Number.isNaN(id)) return;

if (t.ativo === 1) {
alert('Não é permitido excluir o termo ativo.');
return;
}

const ok = confirm(`Excluir o termo ${id}?\n\nEsta ação não poderá ser desfeita.`);
if (!ok) return;

this.carregando = true;

this.service.excluir(id).subscribe({
next: () => this.carregar(),
error: (err) => {
console.error(err);
this.carregando = false;
alert(this.parseErro(err, 'Erro ao excluir termo.'));
},
});
}

// =========================
  // UI helpers
  // =========================

  badgeAtivo(ativo: number | null | undefined): string {
return ativo === 1 ? 'bg-green-100 text-green-800' : 'bg-gray-100 text-gray-800';
}

ativoLabel(ativo: number | null | undefined): string {
return ativo === 1 ? 'ATIVO' : 'INATIVO';
}

formatarData(iso: string | null | undefined): string {
if (!iso) return '—';
const d = new Date(iso);
if (Number.isNaN(d.getTime())) return iso;
return d.toLocaleString('pt-BR');
}

filtraLista(t: TermoConsentimento): boolean {
const f = (this.filtro || '').trim().toLowerCase();
if (!f) return true;

const texto = `${t.id ?? ''} ${t.versao ?? ''} ${t.titulo ?? ''}`.toLowerCase();
return texto.includes(f);
}

private parseErro(err: any, fallback: string): string {
return err?.error?.detail || err?.error?.message || err?.message || fallback;
}
}
