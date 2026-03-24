import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

import {
Periodo,
ReservaCreatePayload,
ReservaPageResponse,
ReservaResponse,
StatusReserva,
TipoSolicitacao,
} from '../api/reservas.api';

export type { Periodo, ReservaCreatePayload, ReservaPageResponse, ReservaResponse, TipoSolicitacao };

export type DecisaoPayload = {
justificativa: string;
};

export type TermoConsentimentoAtivo = {
id: number;
titulo: string;
conteudo: string;
versao: string;
};

export type ReservaListFilters = {
status?: StatusReserva | '';
tipo?: TipoSolicitacao | '';
periodo?: Periodo | '';
page?: number;
size?: number;
};

@Injectable({ providedIn: 'root' })
export class ReservaService {
private readonly baseUrl = '/api/reservas';
private readonly adminBaseUrl = '/api/admin/reservas';
private readonly termoAtivoUrl = '/api/public/termos/consentimento/ativo';

constructor(private http: HttpClient) {}

listarPaginado(filters: ReservaListFilters): Observable<ReservaPageResponse> {
let params = new HttpParams()
.set('page', String(filters.page ?? 0))
.set('size', String(filters.size ?? 20));

if (filters.status) params = params.set('status', filters.status);
if (filters.tipo) params = params.set('tipo', filters.tipo);
if (filters.periodo) params = params.set('periodo', filters.periodo);

return this.http.get<ReservaPageResponse>(this.adminBaseUrl, {
params,
withCredentials: true,
});
}

listarPorIntervalo(de: string, ate: string): Observable<ReservaResponse[]> {
const params = new HttpParams().set('de', de).set('ate', ate);

return this.http.get<ReservaResponse[]>(this.baseUrl, {
params,
withCredentials: true,
});
}

getTermoConsentimentoAtivo(): Observable<TermoConsentimentoAtivo> {
return this.http.get<TermoConsentimentoAtivo>(this.termoAtivoUrl);
}

criarComAnexo(payload: ReservaCreatePayload | Record<string, unknown>, anexo?: File): Observable<ReservaResponse> {
const formData = new FormData();
formData.append('payload', JSON.stringify(payload));

if (anexo) {
formData.append('anexo', anexo, anexo.name);
}

return this.http.post<ReservaResponse>(this.baseUrl, formData);
}

aprovar(id: number, body: DecisaoPayload): Observable<ReservaResponse> {
return this.http.post<ReservaResponse>(`${this.baseUrl}/${id}/aprovar`, body, {
withCredentials: true,
});
}

reprovar(id: number, body: DecisaoPayload): Observable<ReservaResponse> {
return this.http.post<ReservaResponse>(`${this.baseUrl}/${id}/reprovar`, body, {
withCredentials: true,
});
}
}
