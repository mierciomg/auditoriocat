import { Injectable } from '@angular/core';
import { CanActivate, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { catchError, map, of } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class AuthGuard implements CanActivate {

constructor(
private auth: AuthService,
private router: Router
) {}

canActivate() {
return this.auth.verificarSessao().pipe(
map(res => {
if (res?.authenticated) {
return true;
}
this.router.navigate(['/interno/login']);
return false;
}),
catchError(() => {
this.router.navigate(['/interno/login']);
return of(false);
})
);
}
}
