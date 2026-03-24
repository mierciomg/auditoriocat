import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export type ChecklistTipo = 'CHECKIN' | 'CHECKOUT';

export interface ChecklistPergunta {
id: string;              // ex: "ambiente_limpo"
  titulo: string;          // ex: "Ambiente limpo?"
  tipo: 'SIM_NAO' | 'TEXTO' | 'NUMERO' | 'MULTILINHA';
obrigatoria: boolean;
}

export interface ChecklistPublicView {
tipo: ChecklistTipo;
reservaId: number;

// dados para “cabeçalho” institucional
  responsavel: string;
instituicao?: string | null;
email: string;

dataEvento: string; // "YYYY-MM-DD"
  dataFim?: string | null;

periodo: 'MANHA' | 'TARDE' | 'NOITE' | 'INTEGRAL';

// regras de acesso / estado
  permitido: boolean;            // pode responder agora?
  motivoBloqueio?: string | null; // se não permitido, motivo
  jaRespondido: boolean;         // se já respondeu o checklist deste tipo

  perguntas: ChecklistPergunta[];
}

export interface ChecklistPublicSubmit {
token: string;
respostas: Record<string, any>;
}

export interface ChecklistSubmitResponse {
ok: boolean;
mensagem: string;
}

@Injectable({ providedIn: 'root' })
export class ExternoChecklistApi {
constructor(private http: HttpClient) {}

carregarCheckin(token: string): Observable<ChecklistPublicView> {
const params = new HttpParams().set('token', token);
return this.http.get<ChecklistPublicView>('/api/public/checkin', { params });
}

enviarCheckin(payload: ChecklistPublicSubmit): Observable<ChecklistSubmitResponse> {
return this.http.post<ChecklistSubmitResponse>('/api/public/checkin', payload);
}

carregarCheckout(token: string): Observable<ChecklistPublicView> {
const params = new HttpParams().set('token', token);
return this.http.get<ChecklistPublicView>('/api/public/checkout', { params });
}

enviarCheckout(payload: ChecklistPublicSubmit): Observable<ChecklistSubmitResponse> {
return this.http.post<ChecklistSubmitResponse>('/api/public/checkout', payload);
}
}
