import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs/operators';
import { AuthService, LoginResponse } from '../../../core/services/auth.service';

@Component({
standalone: true,
selector: 'app-interno-login',
imports: [CommonModule, FormsModule, RouterLink],
templateUrl: './interno-login.page.html',
})
export class InternoLoginPage {
login = '';
senha = '';

// Esqueci senha
  mostrarEsqueciSenha = false;
loginOuEmail = '';
msgEsqueciSenha: string | null = null;

// Troca de senha (primeiro acesso / senha temporária)
  mostrarTrocaSenha = false;
senhaAtual = '';
novaSenha = '';
confirmarNovaSenha = '';
msgTrocaSenha: string | null = null;

erro: string | null = null;
carregando = false;

constructor(private auth: AuthService, private router: Router) {}

entrar() {
this.erro = null;
this.msgEsqueciSenha = null;
this.msgTrocaSenha = null;

const login = (this.login ?? '').trim();
const senha = (this.senha ?? '').trim();

if (!login || !senha) {
this.erro = 'Informe login e senha.';
return;
}

this.carregando = true;

this.auth
.login(login, senha)
.pipe(finalize(() => (this.carregando = false)))
.subscribe({
next: (res: LoginResponse) => {
if (res?.mustChangePassword) {
this.mostrarTrocaSenha = true;
this.senhaAtual = senha; // já vem preenchida (facilita)
            this.novaSenha = '';
this.confirmarNovaSenha = '';
this.msgTrocaSenha =
'Você está com senha temporária. Troque sua senha para continuar.';
return;
}

this.router.navigate(['/interno']);
},
error: () => {
this.erro = 'Usuário ou senha inválidos.';
},
});
}

abrirEsqueciSenha() {
this.erro = null;
this.msgEsqueciSenha = null;
this.loginOuEmail = (this.login || '').trim();
this.mostrarEsqueciSenha = true;
}

fecharEsqueciSenha() {
this.mostrarEsqueciSenha = false;
this.msgEsqueciSenha = null;
}

enviarRecuperacao() {
this.erro = null;
this.msgEsqueciSenha = null;

const v = (this.loginOuEmail || '').trim();
if (!v) {
this.msgEsqueciSenha = 'Informe seu login ou e-mail cadastrado.';
return;
}

this.carregando = true;

this.auth
.forgotPassword(v)
.pipe(finalize(() => (this.carregando = false)))
.subscribe({
next: () => {
this.msgEsqueciSenha =
'Se existir uma conta com os dados informados, enviaremos um e-mail com instruções.';
},
error: () => {
this.msgEsqueciSenha =
'Se existir uma conta com os dados informados, enviaremos um e-mail com instruções.';
},
});
}

fecharTrocaSenha() {
this.mostrarTrocaSenha = false;
this.msgTrocaSenha = null;
}

trocarSenha() {
this.erro = null;
this.msgTrocaSenha = null;

const atual = (this.senhaAtual ?? '').trim();
const nova = (this.novaSenha ?? '').trim();
const conf = (this.confirmarNovaSenha ?? '').trim();

if (!atual || !nova) {
this.msgTrocaSenha = 'Preencha a senha atual e a nova senha.';
return;
}

if (nova.length < 8) {
this.msgTrocaSenha = 'A nova senha deve ter pelo menos 8 caracteres.';
return;
}

if (nova !== conf) {
this.msgTrocaSenha = 'A confirmação da senha não confere.';
return;
}

this.carregando = true;

this.auth
.changePassword(atual, nova)
.pipe(finalize(() => (this.carregando = false)))
.subscribe({
next: (res) => {
if (!res?.ok) {
this.msgTrocaSenha = 'Não foi possível trocar a senha.';
return;
}
this.mostrarTrocaSenha = false;
this.router.navigate(['/interno']);
},
error: () => {
this.msgTrocaSenha =
'Não foi possível trocar a senha. Verifique a senha atual.';
},
});
}
}
