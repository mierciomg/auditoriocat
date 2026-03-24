import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';

import {
UsuariosAdminApi,
PerfilView,
UsuarioCreateRequest,
} from '../../../core/services/usuarios-admin.api';

@Component({
standalone: true,
selector: 'app-usuarios-novo',
imports: [CommonModule, FormsModule, RouterModule],
templateUrl: './usuarios-novo.page.html',
})
export class UsuariosNovoPage implements OnInit {
private api = inject(UsuariosAdminApi);
private router = inject(Router);

carregando = false;
erro: string | null = null;
sucesso: string | null = null;

perfis: PerfilView[] = [];
carregandoPerfis = false;

// form
  nome = '';
email = '';
telefone: string = '';
login = '';
perfilId: number | null = null;
senhaInicial: string = ''; // opcional

  ngOnInit(): void {
this.carregarPerfis();
}

carregarPerfis(): void {
this.carregandoPerfis = true;
this.api.listarPerfisAtivos().subscribe({
next: (res) => {
this.perfis = Array.isArray(res) ? res : [];
// tenta pré-selecionar TRATA_AMBAS se existir
        const p = this.perfis.find((x) => (x.nome ?? '').toUpperCase() === 'TRATA_AMBAS');
if (p && !this.perfilId) this.perfilId = p.id;
this.carregandoPerfis = false;
},
error: (err: unknown) => {
console.error('[UsuariosNovoPage] Erro ao carregar perfis:', err);
this.perfis = [];
this.erro = 'Erro ao carregar perfis.';
this.carregandoPerfis = false;
},
});
}

voltar(): void {
this.router.navigate(['/interno/usuarios']);
}

salvar(): void {
this.erro = null;
this.sucesso = null;

const payload = this.buildPayload();
if (!payload) return;

this.carregando = true;

this.api.criar(payload).subscribe({
next: (res) => {
this.carregando = false;

if (res?.ok) {
this.sucesso = `Usuário criado com sucesso (ID ${res.id}).`;
// volta para lista após criar
          this.router.navigate(['/interno/usuarios']);
return;
}

this.erro = 'Não foi possível criar o usuário.';
},
error: (err: any) => {
console.error('[UsuariosNovoPage] Erro ao criar usuário:', err);

// tenta pegar mensagem do backend (Spring)
        const msg =
err?.error?.message ||
err?.error?.error ||
err?.message ||
null;

this.erro = msg ? String(msg) : 'Erro ao criar usuário.';
this.carregando = false;
},
});
}

private buildPayload(): UsuarioCreateRequest | null {
const nome = (this.nome ?? '').trim();
const email = (this.email ?? '').trim();
const login = (this.login ?? '').trim();
const telefone = (this.telefone ?? '').trim();
const senhaInicial = (this.senhaInicial ?? '').trim();

if (!nome) {
this.erro = 'Informe o nome.';
return null;
}
if (!email) {
this.erro = 'Informe o e-mail.';
return null;
}
if (!login) {
this.erro = 'Informe o login.';
return null;
}
if (!this.perfilId) {
this.erro = 'Selecione um perfil.';
return null;
}

const payload: UsuarioCreateRequest = {
nome,
email,
login,
perfilId: this.perfilId,
telefone: telefone ? telefone : null,
senhaInicial: senhaInicial ? senhaInicial : null,
};

return payload;
}
}
