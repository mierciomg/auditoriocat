import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterModule } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthService } from '../../core/services/auth.service';

@Component({
selector: 'app-interno-layout',
standalone: true,
imports: [CommonModule, RouterModule],
templateUrl: './interno-layout.html',
})
export class InternoLayout implements OnInit {
private auth = inject(AuthService);
private router = inject(Router);

carregando = true;
saindo = false;

ngOnInit(): void {
// Garante que roles/estado estão carregados para o menu (isAdmin)
    this.auth
.verificarSessao()
.pipe(finalize(() => (this.carregando = false)))
.subscribe({
next: () => {},
error: () => {
// se falhar, segue sem roles; o AuthGuard deve redirecionar se não autenticado
        },
});
}

get isAdmin(): boolean {
return this.auth.isAdmin();
}

get loginAtual(): string | null {
return this.auth.getLogin();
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
