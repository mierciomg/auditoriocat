import { Injectable } from '@angular/core';
import { CanActivate, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { catchError, map, of } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AdminGuard implements CanActivate {

constructor(
private auth: AuthService,
private router: Router
) {}

canActivate() {
return this.auth.verificarSessao().pipe(
map((res) => {
// não autenticado → login
        if (!res?.authenticated) {
this.router.navigate(['/interno/login']);
return false;
}

// autenticado e ADMIN → ok
        if (this.auth.isAdmin()) {
return true;
}

// autenticado, mas não é ADMIN
        this.router.navigate(['/interno/reservas']);
return false;
}),
catchError(() => {
// qualquer erro → login
        this.router.navigate(['/interno/login']);
return of(false);
})
);
}
}
