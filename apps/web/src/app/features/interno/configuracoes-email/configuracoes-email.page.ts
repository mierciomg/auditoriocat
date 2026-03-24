import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
EmailConfigAdminApi,
EmailConfigUpdateRequest,
EmailConfigView,
} from '../../../core/services/email-config-admin.api';

@Component({
selector: 'app-configuracoes-email-page',
standalone: true,
imports: [CommonModule, FormsModule],
templateUrl: './configuracoes-email.page.html',
})
export class ConfiguracoesEmailPage implements OnInit {
private api = inject(EmailConfigAdminApi);

carregando = false;
salvando = false;
erro: string | null = null;
sucesso: string | null = null;

enabled = false;
from = '';
host = '';
port: number | null = 587;
username = '';
password = '';
sslTrust = '';
passwordConfigured = false;

ngOnInit(): void {
this.carregar();
}

carregar(): void {
this.carregando = true;
this.erro = null;
this.sucesso = null;

this.api.carregar().subscribe({
next: (config) => {
this.preencherForm(config);
this.carregando = false;
},
error: (err) => {
console.error('[ConfiguracoesEmailPage] Erro ao carregar:', err);
this.erro = this.parseErro(err, 'Erro ao carregar a configuração de e-mail.');
this.carregando = false;
},
});
}

salvar(): void {
if (this.salvando) return;

if (this.port !== null && this.port <= 0) {
this.erro = 'A porta SMTP deve ser maior que zero.';
return;
}

this.salvando = true;
this.erro = null;
this.sucesso = null;

const payload: EmailConfigUpdateRequest = {
enabled: this.enabled,
from: this.from.trim(),
host: this.host.trim(),
port: this.port,
username: this.username.trim(),
password: this.password.trim() || null,
sslTrust: this.sslTrust.trim(),
};

this.api.salvar(payload).subscribe({
next: (config) => {
this.preencherForm(config);
this.password = '';
this.sucesso = 'Configuração de e-mail salva com sucesso.';
this.salvando = false;
},
error: (err) => {
console.error('[ConfiguracoesEmailPage] Erro ao salvar:', err);
this.erro = this.parseErro(err, 'Erro ao salvar a configuração de e-mail.');
this.salvando = false;
},
});
}

private preencherForm(config: EmailConfigView): void {
this.enabled = !!config.enabled;
this.from = config.from || '';
this.host = config.host || '';
this.port = typeof config.port === 'number' ? config.port : 587;
this.username = config.username || '';
this.sslTrust = config.sslTrust || '';
this.passwordConfigured = !!config.passwordConfigured;
}

private parseErro(err: any, fallback: string): string {
return err?.error?.detail || err?.error?.message || err?.message || fallback;
}
}
