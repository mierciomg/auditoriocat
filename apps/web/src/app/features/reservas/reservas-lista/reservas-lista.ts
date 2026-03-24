import { CommonModule } from '@angular/common';
import { HttpClient, HttpResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { RouterModule } from '@angular/router';

import { Periodo, ReservaPageResponse, ReservaResponse, StatusReserva, TipoSolicitacao } from '../../../core/api/reservas.api';
import { ReservaService } from '../../../core/services/reserva.service';

type AcaoDecisao = 'APROVAR' | 'REPROVAR';
type TipoViewer = 'PDF' | 'IMAGEM' | 'OUTRO';

@Component({
selector: 'app-reservas-lista',
standalone: true,
imports: [CommonModule, FormsModule, RouterModule],
templateUrl: './reservas-lista.html',
})
export class ReservasLista implements OnInit {
reservas: ReservaResponse[] = [];
carregando = false;
erro: string | null = null;

filtroTipo: TipoSolicitacao | '' = '';
filtroStatus: StatusReserva | '' = '';
filtroPeriodo: Periodo | '' = '';

page = 0;
size = 20;
totalPages = 0;
totalElements = 0;

modalAberto = false;
reservaSelecionada: ReservaResponse | null = null;
acao: AcaoDecisao | null = null;
justificativa = '';
erroModal: string | null = null;
processando = false;

anexoAberto = false;
anexoUrlAtual: string | null = null;
anexoNomeAtual: string | null = null;
anexoTipoAtual: TipoViewer = 'OUTRO';
anexoViewerUrlSafe: SafeResourceUrl | null = null;
anexoImageUrl: string | null = null;

private anexoBlobAtual: Blob | null = null;
private anexoObjectUrlAtual: string | null = null;

constructor(
private reservaService: ReservaService,
private http: HttpClient,
private sanitizer: DomSanitizer
) {}

ngOnInit(): void {
this.carregar();
}

trackByReservaId = (_: number, reserva: ReservaResponse) => reserva.id;

carregar(): void {
this.carregando = true;
this.erro = null;

this.reservaService.listarPaginado({
status: this.filtroStatus,
tipo: this.filtroTipo,
periodo: this.filtroPeriodo,
page: this.page,
size: this.size,
}).subscribe({
next: (data: ReservaPageResponse) => {
this.reservas = data.content ?? [];
this.page = data.page ?? 0;
this.size = data.size ?? this.size;
this.totalPages = data.totalPages ?? 0;
this.totalElements = data.totalElements ?? 0;
this.carregando = false;
},
error: (err: unknown) => {
console.error(err);
this.erro = 'Erro ao carregar solicitações.';
this.carregando = false;
},
});
}

aplicarFiltros(): void {
this.page = 0;
this.carregar();
}

limparFiltros(): void {
this.filtroTipo = '';
this.filtroStatus = '';
this.filtroPeriodo = '';
this.aplicarFiltros();
}

paginaAnterior(): void {
if (this.page <= 0 || this.carregando) return;
this.page -= 1;
this.carregar();
}

proximaPagina(): void {
if (this.page + 1 >= this.totalPages || this.carregando) return;
this.page += 1;
this.carregar();
}

abrirModal(reserva: ReservaResponse, acao: AcaoDecisao): void {
this.reservaSelecionada = reserva;
this.acao = acao;
this.justificativa = '';
this.erroModal = null;
this.processando = false;
this.modalAberto = true;
}

fecharModal(): void {
if (this.processando) return;
this.modalAberto = false;
this.reservaSelecionada = null;
this.acao = null;
this.justificativa = '';
this.erroModal = null;
}

confirmar(): void {
if (!this.reservaSelecionada || !this.acao || this.processando) return;

const just = (this.justificativa ?? '').trim();
if (this.acao === 'REPROVAR' && !just) {
this.erroModal = 'Informe a justificativa da reprovação.';
return;
}

this.erroModal = null;
this.processando = true;

const req$ = this.acao === 'APROVAR'
? this.reservaService.aprovar(this.reservaSelecionada.id, { justificativa: just || 'Aprovada.' })
: this.reservaService.reprovar(this.reservaSelecionada.id, { justificativa: just });

req$.subscribe({
next: () => {
this.processando = false;
this.fecharModal();
this.carregar();
},
error: (err: { error?: { detail?: string; message?: string }; message?: string }) => {
this.processando = false;
this.erroModal = err?.error?.detail || err?.error?.message || err?.message || 'Erro ao processar a decisão.';
},
});
}

badgeStatus(status: string): string {
const s = (status || '').toUpperCase();
if (s === 'APROVADA') return 'bg-green-100 text-green-800';
if (s === 'REPROVADA') return 'bg-red-100 text-red-800';
if (s === 'CANCELADA') return 'bg-gray-100 text-gray-800';
return 'bg-yellow-100 text-yellow-800';
}

tituloModal(): string {
return this.acao === 'APROVAR' ? 'Aprovar solicitação' : 'Reprovar solicitação';
}

ajudaJustificativa(): string {
return this.acao === 'REPROVAR' ? 'Justificativa (obrigatória):' : 'Justificativa (opcional):';
}

hasAnexo(r: ReservaResponse): boolean {
return !!r.anexoUrl;
}

getAnexoNome(r: ReservaResponse): string {
return r.anexoNome || 'anexo';
}

verAnexo(r: ReservaResponse): void {
if (!r.anexoUrl) return;

this.anexoUrlAtual = r.anexoUrl;
this.anexoNomeAtual = this.getAnexoNome(r);
this.resetAnexoState();

this.http.get(r.anexoUrl, {
responseType: 'blob',
observe: 'response',
withCredentials: true,
}).subscribe({
next: (resp: HttpResponse<Blob>) => {
const blob = resp.body;
if (!blob) {
this.anexoTipoAtual = 'OUTRO';
this.anexoAberto = true;
return;
}

const contentType = resp.headers.get('Content-Type') || blob.type || '';
const objectUrl = URL.createObjectURL(blob);

this.anexoBlobAtual = blob;
this.anexoObjectUrlAtual = objectUrl;
this.anexoTipoAtual = this.tipoPorContentType(contentType);

if (this.anexoTipoAtual === 'PDF') {
this.anexoViewerUrlSafe = this.sanitizer.bypassSecurityTrustResourceUrl(objectUrl);
}

if (this.anexoTipoAtual === 'IMAGEM') {
this.anexoImageUrl = objectUrl;
}

this.anexoAberto = true;
},
error: (err) => {
console.error(err);
this.anexoTipoAtual = 'OUTRO';
this.anexoAberto = true;
},
});
}

baixarAnexo(r: ReservaResponse, ev?: Event): void {
ev?.preventDefault();
ev?.stopPropagation();
if (!r.anexoUrl) return;
this.downloadBlob(r.anexoUrl, this.getAnexoNome(r));
}

baixarAnexoAtual(ev?: Event): void {
ev?.preventDefault();
ev?.stopPropagation();
if (!this.anexoUrlAtual) return;

if (this.anexoBlobAtual) {
this.forceDownload(this.anexoBlobAtual, this.anexoNomeAtual || 'anexo');
return;
}

this.downloadBlob(this.anexoUrlAtual, this.anexoNomeAtual || 'anexo');
}

fecharAnexo(): void {
this.anexoAberto = false;
this.anexoUrlAtual = null;
this.anexoNomeAtual = null;
this.resetAnexoState();
}

tipoAnexo(url: string | null): TipoViewer {
if (this.anexoAberto && this.anexoUrlAtual && url === this.anexoUrlAtual) {
return this.anexoTipoAtual;
}
return 'OUTRO';
}

private downloadBlob(url: string, filename: string): void {
this.http.get(url, {
responseType: 'blob',
withCredentials: true,
}).subscribe({
next: (blob: Blob) => this.forceDownload(blob, filename),
error: (err) => {
console.error(err);
window.open(url, '_blank', 'noopener');
},
});
}

private forceDownload(blob: Blob, filename: string): void {
const objectUrl = URL.createObjectURL(blob);
const a = document.createElement('a');
a.href = objectUrl;
a.download = filename || 'anexo';
a.style.display = 'none';
document.body.appendChild(a);
a.click();
a.remove();
URL.revokeObjectURL(objectUrl);
}

private tipoPorContentType(contentType: string): TipoViewer {
const ct = (contentType || '').toLowerCase();
if (ct.includes('application/pdf')) return 'PDF';
if (ct.startsWith('image/')) return 'IMAGEM';
return 'OUTRO';
}

private resetAnexoState(): void {
this.anexoViewerUrlSafe = null;
this.anexoImageUrl = null;
this.anexoTipoAtual = 'OUTRO';
this.anexoBlobAtual = null;

if (this.anexoObjectUrlAtual) {
URL.revokeObjectURL(this.anexoObjectUrlAtual);
this.anexoObjectUrlAtual = null;
}
}
}
