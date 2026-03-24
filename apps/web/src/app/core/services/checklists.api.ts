import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type ChecklistTipo = 'CHECKIN' | 'CHECKOUT';

export interface ChecklistAdminView {
tipo: ChecklistTipo;
reservaId: number;

responsavel: string;
email: string;
finalidade: string;
dataEvento: string | null;
periodo: string | null;

realizadoEm: string;                 // ISO do backend
  realizadoPor: string | null;
respostasJson: string | null;

// ✅ mapa para trocar Q_3 -> "Texto da pergunta"
  perguntasMap?: Record<string, string>;
}

@Injectable({ providedIn: 'root' })
export class ChecklistsApiService {
private readonly baseUrl = '/api/admin/checklists';

constructor(private http: HttpClient) {}

listar(params: {
de: string;
ate: string;
tipo?: ChecklistTipo | '' | null;
reservaId?: number | string | '' | null;
q?: string | null;
}): Observable<ChecklistAdminView[]> {
let httpParams = new HttpParams()
.set('de', params.de)
.set('ate', params.ate);

if (params.tipo && String(params.tipo).trim() !== '') {
httpParams = httpParams.set('tipo', String(params.tipo).trim());
}

const rid = params.reservaId;
if (rid !== null && rid !== undefined && String(rid).trim() !== '') {
httpParams = httpParams.set('reservaId', String(rid).trim());
}

const q = params.q?.trim();
if (q) {
httpParams = httpParams.set('q', q);
}

return this.http.get<ChecklistAdminView[]>(this.baseUrl, {
params: httpParams,
});
}
}
