import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type SN = 'S' | 'N';

export interface PerfilView {
id: number;
nome: string;
descricao: string | null;
ativo: SN;
}

export interface UsuarioAdminView {
id: number;
nome: string;
email: string;
telefone: string | null;
login: string;
ativo: SN;
primeiroAcesso: SN;
perfilId: number;
perfilNome: string;
}

export interface UsuarioCreateRequest {
nome: string;
email: string;
telefone?: string | null;
login: string;
perfilId: number;
senhaInicial?: string | null;
}

export interface UsuarioUpdateRequest {
nome: string;
email: string;
telefone?: string | null;
login: string;
perfilId: number;
ativo?: SN | null; // opcional
}

@Injectable({ providedIn: 'root' })
export class UsuariosAdminApi {
private readonly baseUrl = '/api/admin/usuarios';

constructor(private http: HttpClient) {}

// =========================
  // PERFIS
  // =========================
  listarPerfisAtivos(): Observable<PerfilView[]> {
return this.http.get<PerfilView[]>(`${this.baseUrl}/perfis`, {
withCredentials: true,
});
}

// =========================
  // USUÁRIOS
  // =========================
  listar(q?: string): Observable<UsuarioAdminView[]> {
let params = new HttpParams();

const qTrim = (q ?? '').trim();
if (qTrim) {
params = params.set('q', qTrim);
}

return this.http.get<UsuarioAdminView[]>(this.baseUrl, {
params,
withCredentials: true,
});
}

criar(payload: UsuarioCreateRequest): Observable<{ ok: boolean; id: number }> {
return this.http.post<{ ok: boolean; id: number }>(this.baseUrl, payload, {
withCredentials: true,
});
}

atualizar(id: number, payload: UsuarioUpdateRequest): Observable<{ ok: boolean }> {
return this.http.put<{ ok: boolean }>(`${this.baseUrl}/${id}`, payload, {
withCredentials: true,
});
}

ativar(id: number): Observable<{ ok: boolean }> {
return this.http.put<{ ok: boolean }>(`${this.baseUrl}/${id}/ativar`, null, {
withCredentials: true,
});
}

desativar(id: number): Observable<{ ok: boolean }> {
return this.http.put<{ ok: boolean }>(`${this.baseUrl}/${id}/desativar`, null, {
withCredentials: true,
});
}

resetSenha(id: number, novaSenha?: string | null): Observable<{ ok: boolean }> {
const senha = (novaSenha ?? '').trim();
const body = senha ? { novaSenha: senha } : null; // null -> sem body

    return this.http.put<{ ok: boolean }>(`${this.baseUrl}/${id}/reset-senha`, body, {
withCredentials: true,
});
}
}
