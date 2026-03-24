import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export type TermoConsentimento = {
id: number;
titulo: string;
conteudo: string;
versao: string;
ativo: number;      // 0/1
  criadoEm: string;   // ISO
};

export type TermoConsentimentoCreatePayload = {
// Sua entity NÃO gera ID automaticamente (não tem @GeneratedValue),
  // então no fluxo atual do portal interno o ID deve ser enviado.
  id: number;

titulo: string;
conteudo: string;
versao: string;
};

export type TermoConsentimentoUpdatePayload = {
titulo: string;
conteudo: string;
versao: string;
};

@Injectable({ providedIn: 'root' })
export class TermoConsentimentoService {
// IMPORTANTE:
  // Use URL relativa para funcionar em dev/prod sem trocar código.
  // Se você estiver usando proxy do Angular, isso também funciona.
  private baseUrl = `/api/admin/termos/consentimento`;

// DEV: igual seu padrão atual
  private authHeader = 'Basic ' + btoa('admin:Admin@123');

constructor(private http: HttpClient) {}

private headersAuth(): HttpHeaders {
return new HttpHeaders({
Authorization: this.authHeader,
'Content-Type': 'application/json',
});
}

listar(): Observable<TermoConsentimento[]> {
return this.http.get<TermoConsentimento[]>(this.baseUrl, {
headers: this.headersAuth(),
});
}

buscar(id: number): Observable<TermoConsentimento> {
return this.http.get<TermoConsentimento>(`${this.baseUrl}/${id}`, {
headers: this.headersAuth(),
});
}

criar(payload: TermoConsentimentoCreatePayload): Observable<TermoConsentimento> {
return this.http.post<TermoConsentimento>(this.baseUrl, payload, {
headers: this.headersAuth(),
});
}

atualizar(id: number, payload: TermoConsentimentoUpdatePayload): Observable<TermoConsentimento> {
return this.http.put<TermoConsentimento>(`${this.baseUrl}/${id}`, payload, {
headers: this.headersAuth(),
});
}

ativar(id: number): Observable<void> {
return this.http.post<void>(`${this.baseUrl}/${id}/ativar`, {}, {
headers: this.headersAuth(),
});
}

excluir(id: number): Observable<void> {
return this.http.delete<void>(`${this.baseUrl}/${id}`, {
headers: this.headersAuth(),
});
}
}
