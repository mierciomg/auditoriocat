import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import {
Observable,
tap,
switchMap,
catchError,
of,
BehaviorSubject,
map,
throwError,
} from 'rxjs';

export interface AuthMeResponse {
authenticated: boolean;
login?: string;
roles?: string[];
mustChangePassword?: boolean;
}

export interface AuthState {
autenticado: boolean;
login: string | null;
roles: string[];
}

export interface LoginResponse {
ok: boolean;
mustChangePassword?: boolean;
}

export interface ForgotPasswordResponse {
ok: boolean;
message?: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
private readonly baseUrl = '/api/auth';

private autenticado = false;
private roles: string[] = [];
private loginAtual: string | null = null;

private readonly authStateSubject = new BehaviorSubject<AuthState>({
autenticado: false,
login: null,
roles: [],
});

readonly authState$ = this.authStateSubject.asObservable();

constructor(private http: HttpClient) {}

/**
* Faz login (cria sessão).
* Retorna LoginResponse (para abrir modal de troca, etc)
* e atualiza estado interno chamando /me.
*/
login(login: string, senha: string): Observable<LoginResponse> {
return this.http
.post<LoginResponse>(
`${this.baseUrl}/login`,
{ login, senha },
{ withCredentials: true }
)
.pipe(
switchMap((res) =>
this.verificarSessao().pipe(
map(() => ({
ok: true,
mustChangePassword: res?.mustChangePassword === true,
}))
)
),
catchError((err) => throwError(() => err))
);
}

logout(): Observable<void> {
return this.http
.post(`${this.baseUrl}/logout`, {}, { withCredentials: true })
.pipe(
catchError(() => of(null)),
tap(() => this.limparCacheLocal()),
tap(() => this.emitirEstado()),
map(() => void 0)
);
}

forgotPassword(loginOuEmail: string): Observable<ForgotPasswordResponse> {
const payload = { loginOuEmail: (loginOuEmail ?? '').trim() };

if (!payload.loginOuEmail) {
return of({ ok: false, message: 'Informe o login ou e-mail.' });
}

return this.http
.post<ForgotPasswordResponse>(
`${this.baseUrl}/forgot-password`,
payload,
{ withCredentials: true }
)
.pipe(
map((res: any) => {
if (res && typeof res.ok === 'boolean') return res as ForgotPasswordResponse;
return { ok: true } as ForgotPasswordResponse;
}),
catchError(() =>
of({
ok: false,
message: 'Não foi possível enviar agora. Tente novamente.',
})
)
);
}

/**
* Troca senha e depois revalida sessão (/me) para atualizar estado.
*/
changePassword(
senhaAtual: string,
novaSenha: string
): Observable<{ ok: boolean }> {
const payload = {
senhaAtual: (senhaAtual ?? '').trim(),
novaSenha: (novaSenha ?? '').trim(),
};

if (!payload.senhaAtual || !payload.novaSenha) {
return of({ ok: false });
}

return this.http
.post<{ ok: boolean }>(
`${this.baseUrl}/change-password`,
payload,
{ withCredentials: true }
)
.pipe(switchMap((res) => this.verificarSessao().pipe(map(() => res))));
}

verificarSessao(): Observable<AuthMeResponse> {
return this.http
.get<AuthMeResponse>(`${this.baseUrl}/me`, { withCredentials: true })
.pipe(
catchError(() => of({ authenticated: false } as AuthMeResponse)),
tap((res) => {
this.autenticado = res?.authenticated === true;
this.roles = Array.isArray(res?.roles) ? res.roles : [];
this.loginAtual = res?.login ?? null;

if (!this.autenticado) {
this.roles = [];
this.loginAtual = null;
}

this.emitirEstado();
})
);
}

isAutenticado(): boolean {
return this.autenticado;
}

getLogin(): string | null {
return this.loginAtual;
}

getRoles(): string[] {
return this.roles;
}

hasRole(role: string): boolean {
if (!role) return false;
const normalized = role.startsWith('ROLE_') ? role : `ROLE_${role}`;
return this.roles.includes(normalized);
}

isAdmin(): boolean {
return this.hasRole('ADMIN');
}

private limparCacheLocal(): void {
this.autenticado = false;
this.roles = [];
this.loginAtual = null;
}

private emitirEstado(): void {
this.authStateSubject.next({
autenticado: this.autenticado,
login: this.loginAtual,
roles: [...this.roles],
});
}
}
