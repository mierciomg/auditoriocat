import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';

import {
UsuariosAdminApi,
PerfilView,
UsuarioAdminView,
UsuarioUpdateRequest,
SN,
} from '../../../core/services/usuarios-admin.api';

@Component({
standalone: true,
selector: 'app-usuarios-editar',
imports: [CommonModule, FormsModule, RouterModule],
templateUrl: './usuarios-editar.page.html',
})
export class UsuariosEditarPage implements OnInit {
private api = inject(UsuariosAdminApi);
private route = inject(ActivatedRoute);
private router = inject(Router);

carregando = true;
salvando = false;
erro: string | null = null;
sucesso: string | null = null;

id: number | null = null;

perfis: PerfilView[] = [];

// form
  nome = '';
email = '';
telefone: string = '';
login = '';
perfilId: number | null = null;
ativo: SN = 'S';

// flags
  primeiroAcesso: SN = 'N';
perfilNomeAtual: string = '';

ngOnInit(): void {
this.erro = null;
this.sucesso = null;

const idStr = this.route.snapshot.paramMap.get('id');
const idNum = idStr ? Number(idStr) : NaN;

if (!idStr || Number.isNaN(idNum) || idNum <= 0) {
this.carregando = false;
this.erro = 'ID de usuário inválido.';
return;
}
this.id = idNum;

// 1) carrega perfis
    this.api.listarPerfisAtivos().subscribe({
next: (perfis) => {
this.perfis = Array.isArray(perfis) ? perfis : [];

// 2) tenta carregar usuário via state (mais leve)
        // ✅ use history.state (funciona mesmo após a navegação já ter acontecido)
        const stateUser = (history.state?.usuario as UsuarioAdminView | undefined) ?? undefined;

if (stateUser && stateUser.id === this.id) {
this.preencherForm(stateUser);
this.carregando = false;
return;
}

// 3) fallback: busca na listagem geral e acha pelo id
        this.api.listar('').subscribe({
next: (users) => {
const lista = Array.isArray(users) ? users : [];
const encontrado = lista.find((u) => u.id === this.id);

if (!encontrado) {
this.erro = 'Usuário não encontrado.';
this.carregando = false;
return;
}

this.preencherForm(encontrado);
this.carregando = false;
},
error: (err: unknown) => {
console.error('[UsuariosEditarPage] Erro ao carregar usuário:', err);
this.erro = 'Erro ao carregar dados do usuário.';
this.carregando = false;
},
});
},
error: (err: unknown) => {
console.error('[UsuariosEditarPage] Erro ao listar perfis:', err);
this.erro = 'Erro ao carregar perfis.';
this.carregando = false;
},
});
}

private preencherForm(u: UsuarioAdminView): void {
this.nome = u.nome ?? '';
this.email = u.email ?? '';
this.telefone = u.telefone ?? '';
this.login = u.login ?? '';
this.perfilId = u.perfilId ?? null;
this.ativo = (u.ativo ?? 'S') as SN;

this.primeiroAcesso = (u.primeiroAcesso ?? 'N') as SN;
this.perfilNomeAtual = u.perfilNome ?? '';
}

salvar(): void {
if (!this.id) return;
if (this.salvando) return;

this.erro = null;
this.sucesso = null;

// validação mínima front
    if (!this.nome.trim()) {
this.erro = 'Informe o nome.';
return;
}
if (!this.email.trim()) {
this.erro = 'Informe o e-mail.';
return;
}
if (!this.login.trim()) {
this.erro = 'Informe o login.';
return;
}
if (!this.perfilId) {
this.erro = 'Selecione o perfil.';
return;
}

const payload: UsuarioUpdateRequest = {
nome: this.nome.trim(),
email: this.email.trim(),
telefone: this.telefone?.trim() ? this.telefone.trim() : null,
login: this.login.trim(),
perfilId: this.perfilId,
ativo: this.ativo,
};

this.salvando = true;

this.api.atualizar(this.id, payload).subscribe({
next: () => {
this.salvando = false;
this.sucesso = 'Usuário atualizado com sucesso.';
// atualiza "perfil atual" para refletir o que foi salvo
        const p = this.perfis.find((x) => x.id === this.perfilId);
if (p?.nome) this.perfilNomeAtual = p.nome;
},
error: (err: any) => {
console.error('[UsuariosEditarPage] Erro ao atualizar:', err);
this.salvando = false;

const msg =
err?.error?.message ||
err?.error?.error ||
err?.message ||
'Erro ao atualizar usuário.';

this.erro = String(msg);
},
});
}

cancelar(): void {
this.router.navigate(['/interno/usuarios']);
}
}
