import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export interface EmailConfigView {
enabled: boolean;
from: string;
host: string;
port: number;
username: string;
passwordConfigured: boolean;
sslTrust: string;
}

export interface EmailConfigUpdateRequest {
enabled: boolean;
from: string;
host: string;
port: number | null;
username: string;
password?: string | null;
sslTrust: string;
}

@Injectable({ providedIn: 'root' })
export class EmailConfigAdminApi {
private readonly baseUrl = '/api/admin/configuracoes/email';

constructor(private http: HttpClient) {}

carregar(): Observable<EmailConfigView> {
return this.http.get<EmailConfigView>(this.baseUrl, {
withCredentials: true,
});
}

salvar(payload: EmailConfigUpdateRequest): Observable<EmailConfigView> {
return this.http.put<EmailConfigView>(this.baseUrl, payload, {
withCredentials: true,
});
}
}
