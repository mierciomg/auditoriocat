import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterOutlet, RouterLink } from '@angular/router';
import { finalize, Subscription } from 'rxjs';

import { AuthService } from './core/services/auth.service';

@Component({
selector: 'app-root',
standalone: true,
imports: [CommonModule, RouterOutlet, RouterLink],
templateUrl: './app.html',
})
export class App implements OnInit, OnDestroy {
private auth = inject(AuthService);
private router = inject(Router);

autenticado = false;
loginAtual: string | null = null;
saindo = false;

private sub?: Subscription;

ngOnInit(): void {
// ✅ escuta mudanças (login/logout) sem precisar F5
    this.sub = this.auth.authState$.subscribe((state) => {
this.autenticado = state.autenticado;
this.loginAtual = state.login;
});

// ✅ carrega estado inicial (cookie pode já existir)
    this.auth.verificarSessao().subscribe();
}

ngOnDestroy(): void {
this.sub?.unsubscribe();
}

sair(): void {
if (this.saindo) return;
this.saindo = true;

this.auth
.logout()
.pipe(finalize(() => (this.saindo = false)))
.subscribe({
next: () => this.router.navigate(['/interno/login']),
error: () => this.router.navigate(['/interno/login']),
});
}
}
