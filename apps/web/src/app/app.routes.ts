import { Routes } from '@angular/router';

import { AdminGuard } from './core/guards/admin.guard';
import { AuthGuard } from './core/guards/auth.guard';
import { InternoLayout } from './layouts/interno-layout/interno-layout';

export const routes: Routes = [
{
path: '',
loadComponent: () =>
import('./features/agenda/agenda-calendario/agenda-calendario').then((m) => m.AgendaCalendario),
},
{
path: 'externo/checkin',
loadComponent: () =>
import('./features/externo/checkin/externo-checkin.page').then((m) => m.ExternoCheckinPage),
},
{
path: 'externo/checkout',
loadComponent: () =>
import('./features/externo/checkout/externo-checkout.page').then((m) => m.ExternoCheckoutPage),
},
{
path: 'interno/login',
loadComponent: () =>
import('./features/interno/login/interno-login.page').then((m) => m.InternoLoginPage),
},
{
path: 'interno',
component: InternoLayout,
canActivate: [AuthGuard],
children: [
{
path: 'reservas',
loadComponent: () =>
import('./features/reservas/reservas-lista/reservas-lista').then((m) => m.ReservasLista),
},
{
path: 'checklists',
loadComponent: () =>
import('./features/checklists/checklists-lista/checklists-lista').then((m) => m.ChecklistsLista),
},
{
path: 'termos-consentimento',
loadComponent: () =>
import('./features/termos/termos-lista/termos-consentimento-lista').then((m) => m.TermosConsentimentoLista),
},
{
path: 'checklists-admin',
canActivate: [AdminGuard],
loadComponent: () =>
import('./features/interno/checklists-admin/checklists-admin.page').then((m) => m.ChecklistsAdminPage),
},
{
path: 'usuarios/novo',
canActivate: [AdminGuard],
loadComponent: () =>
import('./features/interno/usuarios/usuarios-novo.page').then((m) => m.UsuariosNovoPage),
},
{
path: 'usuarios/editar/:id',
canActivate: [AdminGuard],
loadComponent: () =>
import('./features/interno/usuarios/usuarios-editar.page').then((m) => m.UsuariosEditarPage),
},
{
path: 'usuarios',
canActivate: [AdminGuard],
loadComponent: () =>
import('./features/interno/usuarios/usuarios-lista.page').then((m) => m.UsuariosListaPage),
},
{
path: 'configuracoes/email',
canActivate: [AdminGuard],
loadComponent: () =>
import('./features/interno/configuracoes-email/configuracoes-email.page').then((m) => m.ConfiguracoesEmailPage),
},
{ path: '', redirectTo: 'reservas', pathMatch: 'full' },
],
},
{ path: '**', redirectTo: '' },
];
