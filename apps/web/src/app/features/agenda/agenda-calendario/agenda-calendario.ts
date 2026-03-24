import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ReservaCreatePayload, ReservaResponse } from '../../../core/api/reservas.api';
import { ReservaService } from '../../../core/services/reserva.service';

type TipoSolicitacao = 'INTERNA' | 'EXTERNA';
type Periodo = 'INTEGRAL' | 'MANHA' | 'TARDE' | 'NOITE';

type DiaCalendario = {
date: Date;
iso: string;
dia: number;
mesAtual: boolean;
passado: boolean;
reservas: ReservaResponse[];
bgClass: string;
};

type TooltipState = {
visible: boolean;
x: number;
y: number;
titulo: string;
linhas: string[];
};

type TermoConsentimentoAtivo = {
id: number;
titulo: string;
conteudo: string;
versao: string;
};

@Component({
selector: 'app-agenda-calendario',
standalone: true,
imports: [CommonModule, FormsModule],
templateUrl: './agenda-calendario.html',
changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AgendaCalendario implements OnInit {
dias: DiaCalendario[] = [];
tituloMesAno = '';
private viewDate = new Date();
private readonly reservasPorDia = new Map<string, ReservaResponse[]>();

reservas: ReservaResponse[] = [];
carregando = false;

modalAberto = false;
enviando = false;
msgErro = '';
msgSucesso = '';

finalidades: string[] = [
'Treinamento',
'Reunião',
'Palestra',
'Cerimônia',
'Evento institucional',
'Outro',
];

form: ReservaCreatePayload = {
tipoSolicitacao: 'INTERNA' as TipoSolicitacao,
instituicao: '',
responsavel: '',
email: '',
telefone: '',
dataEvento: '',
dataFim: '',
periodo: 'INTEGRAL' as Periodo,
finalidade: '',
observacoes: '',
};

anexoArquivo: File | undefined;

modalTermoAberto = false;
carregandoTermo = false;
termoAtivo: TermoConsentimentoAtivo | null = null;
aceiteTermo = false;

private snapshotFormParaEnvio: ReservaCreatePayload | null = null;
private snapshotAnexoParaEnvio: File | undefined = undefined;

tooltip: TooltipState = {
visible: false,
x: 0,
y: 0,
titulo: '',
linhas: [],
};

detalhesDiaAberto = false;
diaDetalhe: DiaCalendario | null = null;
reservasDiaDetalhe: ReservaResponse[] = [];
detalheReservaAberto = false;
reservaDetalhe: ReservaResponse | null = null;

constructor(
private reservaService: ReservaService,
private cdr: ChangeDetectorRef,
) {}

ngOnInit(): void {
this.irHoje();
}

irHoje(): void {
const hoje = new Date();
this.viewDate = new Date(hoje.getFullYear(), hoje.getMonth(), 1);
this.rebuildCalendarioECarregar();
}

anterior(): void {
this.viewDate = new Date(this.viewDate.getFullYear(), this.viewDate.getMonth() - 1, 1);
this.rebuildCalendarioECarregar();
}

proximo(): void {
this.viewDate = new Date(this.viewDate.getFullYear(), this.viewDate.getMonth() + 1, 1);
this.rebuildCalendarioECarregar();
}

trackByIso = (_: number, dia: DiaCalendario) => dia.iso;
trackByReservaId = (_: number, reserva: ReservaResponse) => reserva.id;

reservasPreview(dia: DiaCalendario): ReservaResponse[] {
return dia.reservas.slice(0, 2);
}

outrasReservasCount(dia: DiaCalendario): number {
return Math.max(dia.reservas.length - 2, 0);
}

private rebuildCalendarioECarregar(): void {
this.construirDiasBase();
this.atualizarTitulo();
this.cdr.markForCheck();
this.carregarReservasDoRangeVisivel();
}

private atualizarTitulo(): void {
const mes = this.viewDate.toLocaleDateString('pt-BR', { month: 'long' });
const ano = this.viewDate.getFullYear();
this.tituloMesAno = `${mes} de ${ano}`;
}

private construirDiasBase(): void {
const ano = this.viewDate.getFullYear();
const mes = this.viewDate.getMonth();
const primeiroDiaMes = new Date(ano, mes, 1);
const ultimoDiaMes = new Date(ano, mes + 1, 0);
const start = new Date(primeiroDiaMes);
start.setDate(start.getDate() - start.getDay());

const end = new Date(ultimoDiaMes);
end.setDate(end.getDate() + (6 - end.getDay()));

const dias: DiaCalendario[] = [];
const cursor = new Date(start);

while (cursor <= end) {
const iso = this.toISODate(cursor);
const passado = this.isDiaPassado(iso);

dias.push({
date: new Date(cursor),
iso,
dia: cursor.getDate(),
mesAtual: cursor.getMonth() === mes,
passado,
reservas: [],
bgClass: passado ? 'bg-gray-50' : '',
});

cursor.setDate(cursor.getDate() + 1);
}

this.dias = dias;
}

private carregarReservasDoRangeVisivel(): void {
if (!this.dias.length) return;

this.carregando = true;
const de = this.dias[0].iso;
const ate = this.dias[this.dias.length - 1].iso;

this.reservaService.listarPorIntervalo(de, ate).subscribe({
next: (data: ReservaResponse[]) => {
this.reservas = data ?? [];
this.reconstruirMapaReservasPorDia();
this.carregando = false;
this.cdr.markForCheck();
},
error: () => {
this.reservas = [];
this.reservasPorDia.clear();
this.atualizarDiasComReservas();
this.carregando = false;
this.cdr.markForCheck();
},
});
}

isDiaPassado(iso?: string | null): boolean {
if (!iso) return false;
const d = this.parseISODate(iso);
d.setHours(0, 0, 0, 0);
return d.getTime() < this.inicioHoje().getTime();
}

badgeClass(r: ReservaResponse): string {
const st = (r.status ?? '').toUpperCase();

if (st === 'APROVADA') return 'bg-red-600 text-white';
if (st === 'PENDENTE') return 'bg-amber-200 text-amber-900 border border-amber-300';
if (st === 'REPROVADA' || st === 'CANCELADA') return 'bg-slate-200 text-slate-800 border border-slate-300';

return 'bg-amber-200 text-amber-900 border border-amber-300';
}

badgeTexto(r: ReservaResponse): string {
const st = (r.status ?? '').toUpperCase();
const per = (r.periodo ?? '').toUpperCase();
return `${st || 'PENDENTE'} ${per || ''}`.trim();
}

showTooltip(ev: MouseEvent, r: ReservaResponse): void {
this.tooltip = {
visible: true,
x: ev.clientX + 14,
y: ev.clientY + 14,
titulo: 'Detalhes da solicitação',
linhas: [
`Tipo: ${(r.tipoSolicitacao ?? '').toUpperCase()}`,
`Período: ${(r.periodo ?? '').toUpperCase()}`,
`Instituição: ${r.instituicao ?? ''}`,
`Finalidade: ${r.finalidade ?? ''}`,
],
};
}

moveTooltip(ev: MouseEvent): void {
if (!this.tooltip.visible) return;
this.tooltip.x = ev.clientX + 14;
this.tooltip.y = ev.clientY + 14;
}

hideTooltip(): void {
this.tooltip.visible = false;
}

abrirDetalhesDia(dia: DiaCalendario): void {
this.msgErro = '';
this.msgSucesso = '';
this.diaDetalhe = dia;
this.reservasDiaDetalhe = dia.reservas;
this.detalhesDiaAberto = true;
this.detalheReservaAberto = false;
this.reservaDetalhe = null;
}

fecharDetalhesDia(): void {
this.detalhesDiaAberto = false;
this.diaDetalhe = null;
this.reservasDiaDetalhe = [];
this.detalheReservaAberto = false;
this.reservaDetalhe = null;
}

abrirDetalheReserva(r: ReservaResponse): void {
this.reservaDetalhe = r;
this.detalheReservaAberto = true;
}

fecharDetalheReserva(): void {
this.detalheReservaAberto = false;
this.reservaDetalhe = null;
}

abrirModalNovaSolicitacao(dia?: DiaCalendario): void {
this.msgErro = '';
this.msgSucesso = '';

if (this.carregando) {
this.msgErro = 'Aguarde: carregando agenda do mês...';
return;
}

if (dia?.passado) {
this.modalAberto = false;
this.msgErro = 'Não é possível realizar solicitação para data no passado.';
return;
}

this.form.periodo = 'INTEGRAL';

if (dia?.iso && this.existeConflitoAprovado(dia.iso, dia.iso, this.form.periodo)) {
this.modalAberto = false;
this.msgErro = 'Dia indisponível: já existe uma reserva APROVADA para o período.';
return;
}

this.modalAberto = true;
this.enviando = false;

if (dia?.iso) {
this.form.dataEvento = dia.iso;
this.form.dataFim = dia.iso;
}

this.anexoArquivo = undefined;
this.fecharModalTermo();
}

fecharModalNovaSolicitacao(): void {
this.modalAberto = false;
this.msgErro = '';
this.msgSucesso = '';
this.anexoArquivo = undefined;
this.fecharModalTermo();
}

onAnexoSelecionado(event: Event): void {
event.stopPropagation();
const input = event.target as HTMLInputElement;
this.anexoArquivo = input.files?.[0] ?? undefined;
this.msgErro = '';
}

abrirTermoAntesDeEnviar(): void {
this.msgErro = '';
this.msgSucesso = '';

if (this.enviando || this.carregandoTermo || this.modalTermoAberto) return;

if (!this.validarFormularioAntesDoEnvio()) return;

this.snapshotFormParaEnvio = { ...(this.form as ReservaCreatePayload) };
this.snapshotAnexoParaEnvio = this.anexoArquivo;
this.carregandoTermo = true;
this.termoAtivo = null;
this.aceiteTermo = false;
this.cdr.markForCheck();

this.reservaService.getTermoConsentimentoAtivo().subscribe({
next: (termo: TermoConsentimentoAtivo) => {
this.termoAtivo = termo;
this.carregandoTermo = false;
this.modalTermoAberto = true;
this.cdr.markForCheck();
},
error: () => {
this.carregandoTermo = false;
this.msgErro = 'Não foi possível carregar o Termo de Consentimento. Tente novamente.';
},
});
}

confirmarEnvioComAceite(): void {
this.msgErro = '';
this.msgSucesso = '';

if (!this.termoAtivo) {
this.msgErro = 'Termo não carregado. Tente novamente.';
return;
}
if (!this.aceiteTermo) {
this.msgErro = 'Você precisa concordar com o termo para enviar a solicitação.';
return;
}
if (!this.snapshotFormParaEnvio) {
this.msgErro = 'Formulário indisponível para envio. Feche e abra novamente.';
return;
}

const deISO = this.snapshotFormParaEnvio.dataEvento;
const ateISO = this.snapshotFormParaEnvio.dataFim ?? this.snapshotFormParaEnvio.dataEvento;
if (this.existeConflitoAprovado(deISO, ateISO, this.snapshotFormParaEnvio.periodo)) {
this.msgErro = 'Conflito: já existe reserva APROVADA para o período/datas informados.';
return;
}

this.enviando = true;

const payload = {
...this.snapshotFormParaEnvio,
termoId: this.termoAtivo.id,
aceiteTermo: true,
};

this.reservaService.criarComAnexo(payload, this.snapshotAnexoParaEnvio).subscribe({
next: () => {
this.msgSucesso = 'Solicitação enviada com sucesso.';
this.enviando = false;
this.carregarReservasDoRangeVisivel();
this.fecharModalTermo();
setTimeout(() => this.fecharModalNovaSolicitacao(), 600);
this.cdr.markForCheck();
},
error: (err: { status?: number; error?: unknown }) => {
if (err?.status === 409) {
this.msgErro = String((err.error as { message?: string; mensagem?: string } | undefined)?.message
?? (err.error as { message?: string; mensagem?: string } | undefined)?.mensagem
?? err.error
?? 'Conflito: já existe reserva APROVADA para o período/datas informados.');
} else {
this.msgErro = err?.status
? `Falha ao enviar a solicitação (HTTP ${err.status}).`
: 'Falha ao enviar a solicitação. Tente novamente.';
}
this.enviando = false;
this.cdr.markForCheck();
},
});
}

fecharModalTermo(): void {
this.modalTermoAberto = false;
this.carregandoTermo = false;
this.termoAtivo = null;
this.aceiteTermo = false;
this.snapshotFormParaEnvio = null;
this.snapshotAnexoParaEnvio = undefined;
this.cdr.markForCheck();
}

enviarSolicitacao(event?: Event): void {
event?.preventDefault();
event?.stopPropagation();
this.abrirTermoAntesDeEnviar();
}

private validarFormularioAntesDoEnvio(): boolean {
if (!this.form.tipoSolicitacao) {
this.msgErro = 'Informe o Tipo de Solicitação.';
return false;
}
if (!this.form.periodo) {
this.msgErro = 'Informe o Período.';
return false;
}
if (!this.form.instituicao?.trim()) {
this.msgErro = 'Informe a Instituição.';
return false;
}
if (!this.form.responsavel?.trim()) {
this.msgErro = 'Informe o Responsável.';
return false;
}
if (!this.form.email?.trim()) {
this.msgErro = 'Informe o Email.';
return false;
}
if (!this.form.telefone?.trim()) {
this.msgErro = 'Informe o Telefone.';
return false;
}
if (!this.form.finalidade?.trim()) {
this.msgErro = 'Informe a Finalidade.';
return false;
}
if (!this.form.dataEvento) {
this.msgErro = 'Informe a Data Inicial.';
return false;
}
if (!this.form.dataFim) {
this.msgErro = 'Informe a Data Final.';
return false;
}
if (this.isDiaPassado(this.form.dataEvento) || this.isDiaPassado(this.form.dataFim ?? this.form.dataEvento)) {
this.msgErro = 'Não é possível realizar solicitação para data no passado.';
return false;
}
if (this.form.tipoSolicitacao === 'EXTERNA' && !this.anexoArquivo) {
this.msgErro = 'Anexo é obrigatório para solicitação EXTERNA.';
return false;
}

const deISO = this.form.dataEvento;
const ateISO = this.form.dataFim ?? this.form.dataEvento;
if (this.existeConflitoAprovado(deISO, ateISO, this.form.periodo)) {
this.msgErro = 'Conflito: já existe reserva APROVADA para o período/datas informados.';
return false;
}

return true;
}

private reconstruirMapaReservasPorDia(): void {
this.reservasPorDia.clear();

for (const reserva of this.reservas) {
const inicio = this.parseISODate(reserva.dataEvento);
const fim = this.parseISODate(reserva.dataFim ?? reserva.dataEvento);
const cursor = new Date(inicio);

while (cursor.getTime() <= fim.getTime()) {
const iso = this.toISODate(cursor);
const lista = this.reservasPorDia.get(iso) ?? [];
lista.push(reserva);
this.reservasPorDia.set(iso, lista);
cursor.setDate(cursor.getDate() + 1);
}
}

this.atualizarDiasComReservas();
}

private atualizarDiasComReservas(): void {
this.dias = this.dias.map((dia) => {
const reservas = this.reservasPorDia.get(dia.iso) ?? [];
return {
...dia,
reservas,
bgClass: dia.passado ? 'bg-gray-50' : this.calcularBgClass(reservas),
};
});
this.cdr.markForCheck();
}

private calcularBgClass(reservas: ReservaResponse[]): string {
if (!reservas.length) return '';
if (reservas.some((r) => this.isAprovadaStatus(r.status))) return 'bg-red-50';
if (reservas.some((r) => (r.status ?? '').toUpperCase() === 'PENDENTE')) return 'bg-amber-50';
return 'bg-slate-100';
}

private existeConflitoAprovado(deISO: string, ateISO: string, periodo: unknown): boolean {
const de = this.parseISODate(deISO);
const ate = this.parseISODate(ateISO);

return this.reservas.some((r) => {
if (!this.isAprovadaStatus(r.status)) return false;

const ini = this.parseISODate(r.dataEvento);
const fim = this.parseISODate(r.dataFim ?? r.dataEvento);
const sobrepoe = ini.getTime() <= ate.getTime() && fim.getTime() >= de.getTime();

return sobrepoe && this.conflitaPeriodo(r.periodo, periodo);
});
}

private isAprovadaStatus(status: unknown): boolean {
const st = String(status ?? '').toUpperCase();
return st === 'APROVADA' || st === 'APROVADO';
}

private conflitaPeriodo(existente: unknown, candidato: unknown): boolean {
const a = String(existente ?? '').toUpperCase();
const b = String(candidato ?? '').toUpperCase();

if (!a || !b) return true;
if (a === 'INTEGRAL' || b === 'INTEGRAL') return true;
return a === b;
}

private inicioHoje(): Date {
const d = new Date();
d.setHours(0, 0, 0, 0);
return d;
}

private toISODate(d: Date): string {
const y = d.getFullYear();
const m = String(d.getMonth() + 1).padStart(2, '0');
const day = String(d.getDate()).padStart(2, '0');
return `${y}-${m}-${day}`;
}

private parseISODate(iso: string): Date {
const [y, m, d] = iso.split('-').map((x) => Number(x));
return new Date(y, (m ?? 1) - 1, d ?? 1);
}
}
