import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export type ChecklistQuestionType = 'RADIO' | 'TEXT' | 'CHECK';

export interface ChecklistQuestion {
key: string;
label: string;
type: ChecklistQuestionType;
required: boolean;
options?: string[] | null;
}

export interface ChecklistPublicView {
reservaId: number;
tipoSolicitacao: string;
responsavel: string;
email: string;
finalidade: string;
dataEvento: string; // yyyy-mm-dd
  dataFim?: string | null;
periodo: string;

tipoChecklist: 'CHECKIN' | 'CHECKOUT';
permitidoHoje: boolean;
jaRespondido: boolean;
motivoBloqueio?: string | null;

// ✅ nome conforme JSON do backend
  perguntas: ChecklistQuestion[];
}

// ✅ DTO que o backend espera (ChecklistSubmitRequest)
export interface ChecklistSubmitRequest {
email: string;
preenchidoPor?: string | null;
now?: string | null; // ISO string
  respostasJson: string; // JSON.stringify(answers)
}

@Injectable({ providedIn: 'root' })
export class PublicChecklistApi {
constructor(private http: HttpClient) {}

// ✅ Backend: /api/public/checklists/checkin/{token}
  viewCheckin(token: string): Observable<ChecklistPublicView> {
return this.http.get<ChecklistPublicView>(
`/api/public/checklists/checkin/${encodeURIComponent(token)}`
);
}

submitCheckin(token: string, body: ChecklistSubmitRequest): Observable<void> {
return this.http.post<void>(
`/api/public/checklists/checkin/${encodeURIComponent(token)}`,
body
);
}

// ✅ Backend: /api/public/checklists/checkout/{token}
  viewCheckout(token: string): Observable<ChecklistPublicView> {
return this.http.get<ChecklistPublicView>(
`/api/public/checklists/checkout/${encodeURIComponent(token)}`
);
}

submitCheckout(token: string, body: ChecklistSubmitRequest): Observable<void> {
return this.http.post<void>(
`/api/public/checklists/checkout/${encodeURIComponent(token)}`,
body
);
}
}
