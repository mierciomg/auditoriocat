import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
ChecklistsApiService,
ChecklistAdminView,
ChecklistTipo,
} from '../../../core/services/checklists.api';

@Component({
selector: 'app-checklists-lista',
standalone: true,
imports: [CommonModule, FormsModule],
templateUrl: './checklists-lista.html',
})
export class ChecklistsLista {
private api = inject(ChecklistsApiService);

carregando = false;
msgErro: string | null = null;

resultados: ChecklistAdminView[] = [];

// filtros
  filtroDe = this.toYmd(this.addDays(new Date(), -30));
filtroAte = this.toYmd(new Date());
filtroTipo: ChecklistTipo | '' = '';
filtroReservaId: string = '';
filtroQ: string = '';

// modal
  modalAberto = false;
itemModal: ChecklistAdminView | null = null;
respostasFormatadas: Array<{ chave: string; valor: unknown }> = [];

buscar() {
this.msgErro = '';
this.resultados = [];

if (!this.filtroDe || !this.filtroAte) {
this.msgErro = 'Os campos "De" e "Até" são obrigatórios.';
return;
}

this.carregando = true;

let reservaIdNum: number | undefined = undefined;
const rid = this.filtroReservaId?.trim();
if (rid) {
const n = Number(rid);
if (!Number.isFinite(n) || n <= 0) {
this.msgErro = 'Reserva ID inválido. Informe um número válido (ex.: 123).';
this.carregando = false;
return;
}
reservaIdNum = n;
}

this.api
.listar({
de: this.filtroDe,
ate: this.filtroAte,
tipo: this.filtroTipo || undefined,
reservaId: reservaIdNum,
q: this.filtroQ || undefined,
})
.subscribe({
next: (res: ChecklistAdminView[]) => {
this.resultados = res;
this.carregando = false;
},
error: (err: HttpErrorResponse) => {
this.msgErro = 'Erro ao consultar checklists.';
console.error(err);
this.carregando = false;
},
});
}

abrirModal(item: ChecklistAdminView) {
this.itemModal = item;
this.modalAberto = true;
this.respostasFormatadas = [];

// ✅ mapa "Q_3" -> "Texto da pergunta"
    const map = item.perguntasMap || {};

try {
const obj: unknown = JSON.parse(item.respostasJson || '{}');

if (obj && typeof obj === 'object' && !Array.isArray(obj)) {
const rec = obj as Record<string, unknown>;

// ✅ troca chave técnica pelo label quando existir
        this.respostasFormatadas = Object.keys(rec).map((k) => ({
chave: map[k] || k,
valor: rec[k],
}));
return;
}

// se não for objeto, mostra como raw
      this.respostasFormatadas = [{ chave: 'raw', valor: obj }];
} catch {
this.respostasFormatadas = [{ chave: 'raw', valor: item.respostasJson }];
}
}

fecharModal() {
this.modalAberto = false;
this.itemModal = null;
this.respostasFormatadas = [];
}

fmtDataHora(iso: string) {
if (!iso) return '';
const d = new Date(iso);
if (Number.isNaN(d.getTime())) return iso; // ✅ evita "Invalid Date"
    return d.toLocaleString('pt-BR');
}

badgeClass(tipo: ChecklistTipo) {
return tipo === 'CHECKIN'
? 'bg-emerald-600 text-white'
: 'bg-indigo-600 text-white';
}

private addDays(d: Date, days: number) {
const x = new Date(d);
x.setDate(x.getDate() + days);
return x;
}

private toYmd(d: Date) {
const yyyy = d.getFullYear();
const mm = String(d.getMonth() + 1).padStart(2, '0');
const dd = String(d.getDate()).padStart(2, '0');
return `${yyyy}-${mm}-${dd}`;
}
}
