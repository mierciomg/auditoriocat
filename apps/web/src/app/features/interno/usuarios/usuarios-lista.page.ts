import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';

import {
UsuariosAdminApi,
UsuarioAdminView,
} from '../../../core/services/usuarios-admin.api';

@Component({
standalone: true,
selector: 'app-usuarios-lista',
imports: [CommonModule, FormsModule, RouterModule],
templateUrl: './usuarios-lista.page.html',
})
export class UsuariosListaPage implements OnInit {
private api = inject(UsuariosAdminApi);
private router = inject(Router);

carregando = false;
carregandoAcaoId: number | null = null;
erro: string | null = null;

q = '';
usuarios: UsuarioAdminView[] = [];

ngOnInit(): void {
this.buscar();
}

buscar(): void {
this.erro = null;
this.carregando = true;

const qTrim = (this.q ?? '').trim();

this.api.listar(qTrim).subscribe({
next: (res) => {
this.usuarios = Array.isArray(res) ? res : [];
this.carregando = false;
},
error: (err: unknown) => {
console.error('[UsuariosListaPage] Erro ao listar usuários:', err);
this.erro = 'Erro ao listar usuários.';
this.usuarios = [];
this.carregando = false;
},
});
}

limpar(): void {
this.q = '';
this.buscar();
}

toggleAtivo(u: UsuarioAdminView): void {
if (!u?.id) return;
if (this.carregandoAcaoId === u.id) return;

const vaiDesativar = u.ativo === 'S';
const msg = vaiDesativar
? `Desativar o usuário "${u.nome}"?`
: `Ativar o usuário "${u.nome}"?`;

if (!confirm(msg)) return;

this.erro = null;
this.carregandoAcaoId = u.id;

const req$ = vaiDesativar ? this.api.desativar(u.id) : this.api.ativar(u.id);

req$.subscribe({
next: () => {
u.ativo = vaiDesativar ? 'N' : 'S';
this.carregandoAcaoId = null;
},
error: (err: unknown) => {
console.error('[UsuariosListaPage] Erro ao atualizar status:', err);
this.erro = 'Erro ao atualizar status do usuário.';
this.carregandoAcaoId = null;
},
});
}

resetSenha(u: UsuarioAdminView): void {
if (!u?.id) return;
if (this.carregandoAcaoId === u.id) return;

const ok = confirm(
`Resetar a senha do usuário "${u.nome}"?\n\n` +
`Ele voltará a ficar como "primeiro acesso".`
);
if (!ok) return;

this.erro = null;
this.carregandoAcaoId = u.id;

this.api.resetSenha(u.id, null).subscribe({
next: () => {
u.primeiroAcesso = 'S';
this.carregandoAcaoId = null;
},
error: (err: unknown) => {
console.error('[UsuariosListaPage] Erro ao resetar senha:', err);
this.erro = 'Erro ao resetar senha.';
this.carregandoAcaoId = null;
},
});
}

editar(u: UsuarioAdminView): void {
if (!u?.id) return;

this.router.navigate(['/interno', 'usuarios', 'editar', u.id], {
state: { usuario: u }, // opcional (ajuda a evitar refetch)
    });
}

criarNovo(): void {
this.router.navigate(['/interno', 'usuarios', 'novo']);
}
}
