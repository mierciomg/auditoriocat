import { CommonModule } from '@angular/common';
import { Component, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ChecklistPublicView, PublicChecklistApi } from '../../../core/services/public-checklist.api';

@Component({
  selector: 'app-externo-checkout',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="page">
      <div class="card">
        <div class="header">
          <div class="title">Check-out do Auditorio</div>
          <div class="subtitle">Portal Externo - CBMES</div>
        </div>
        <div *ngIf="loading()">Carregando...</div>
        <div *ngIf="error()" class="alert error">{{ error() }}</div>

        <ng-container *ngIf="data() as d">
          <div class="meta">
            <div><b>Responsavel:</b> {{ d.responsavel }}</div>
            <div><b>Finalidade:</b> {{ d.finalidade }}</div>
            <div><b>Data:</b> {{ d.dataEvento }} <span *ngIf="d.dataFim">ate {{ d.dataFim }}</span></div>
            <div><b>Periodo:</b> {{ d.periodo }}</div>
          </div>

          <div *ngIf="!d.permitidoHoje" class="alert warn">{{ d.motivoBloqueio || 'Check-out indisponivel no momento.' }}</div>
          <div *ngIf="success()" class="alert ok">Check-out enviado com sucesso.</div>
          <div *ngIf="d.jaRespondido && !success()" class="alert ok">Este check-out ja foi respondido.</div>

          <form *ngIf="d.permitidoHoje && !d.jaRespondido" (ngSubmit)="submit()" class="form">
            <div class="q" *ngFor="let q of d.perguntas">
              <div class="qlabel">{{ q.label }} <span *ngIf="q.required" class="req">*</span></div>

              <ng-container [ngSwitch]="q.type">
                <div *ngSwitchCase="'RADIO'" class="radio">
                  <label *ngFor="let opt of (q.options || [])" class="choiceItem">
                    <input type="radio" [name]="q.key" [value]="opt" [(ngModel)]="answers[q.key]" [required]="q.required" />
                    <span>{{ opt }}</span>
                  </label>
                </div>

                <div *ngSwitchCase="'CHECK'" class="radio">
                  <label *ngFor="let opt of (q.options || [])" class="choiceItem">
                    <input type="checkbox" [name]="q.key + '_' + opt" [checked]="hasChecked(q.key, opt)" (change)="toggleChecked(q.key, opt, $any($event.target).checked)" />
                    <span>{{ opt }}</span>
                  </label>
                </div>

                <div *ngSwitchDefault>
                  <textarea class="textarea" [name]="q.key" [(ngModel)]="answers[q.key]" [required]="q.required"></textarea>
                </div>
              </ng-container>

              <div *ngIf="(q.options || []).length === 0 && q.type !== 'TEXT'" class="alert warn" style="margin-top:10px">
                Pergunta sem opcoes cadastradas.
              </div>
            </div>

            <button class="btn" type="submit" [disabled]="submitting()">Enviar Check-out</button>
          </form>
        </ng-container>

        <div class="footer"><a routerLink="/">Voltar ao calendario</a></div>
      </div>
    </div>
  `,
  styles: [`
    .page{min-height:100vh;display:flex;align-items:center;justify-content:center;padding:24px;background:#0b1220}
    .card{width:100%;max-width:820px;background:#0f172a;border:1px solid #1f2a44;border-radius:16px;padding:18px;color:#e2e8f0;box-shadow:0 10px 30px rgba(0,0,0,.35)}
    .header{margin-bottom:12px}.title{font-size:20px;font-weight:700}.subtitle{color:#94a3b8;font-size:13px;margin-top:2px}
    .meta{display:grid;gap:6px;background:#0b1324;border:1px solid #1f2a44;border-radius:12px;padding:12px;margin:12px 0}
    .form{margin-top:12px}.q{padding:12px;border:1px solid #1f2a44;border-radius:12px;margin-bottom:10px;background:#0b1324}
    .qlabel{font-weight:600;margin-bottom:8px}.req{color:#fca5a5}.radio{display:flex;gap:12px;flex-wrap:wrap}
    .choiceItem{display:flex;gap:8px;align-items:center;padding:8px 10px;border:1px solid #1f2a44;border-radius:10px;background:#0f172a}
    .textarea{width:100%;min-height:84px;border-radius:10px;border:1px solid #1f2a44;background:#0f172a;color:#e2e8f0;padding:10px;outline:none}
    .btn{width:100%;padding:12px 14px;border-radius:12px;border:1px solid #334155;background:#111c33;color:#e2e8f0;font-weight:700;cursor:pointer}
    .btn:disabled{opacity:.6;cursor:not-allowed}.alert{padding:10px 12px;border-radius:12px;border:1px solid #334155;margin-top:10px}
    .error{border-color:#7f1d1d;background:#2a0f12}.warn{border-color:#7c2d12;background:#2a160f}.ok{border-color:#14532d;background:#0f2a1a}
    .footer{margin-top:14px;color:#94a3b8;font-size:13px}.footer a{color:#93c5fd;text-decoration:none}
  `],
})
export class ExternoCheckoutPage {
  loading = signal(true);
  submitting = signal(false);
  success = signal(false);
  error = signal<string | null>(null);
  data = signal<ChecklistPublicView | null>(null);

  answers: Record<string, any> = {};
  private token = '';

  constructor(private route: ActivatedRoute, private api: PublicChecklistApi) {
    this.token = this.route.snapshot.queryParamMap.get('token') || '';
    if (!this.token) {
      this.loading.set(false);
      this.error.set('Token nao informado.');
      return;
    }

    this.api.viewCheckout(this.token).subscribe({
      next: (d) => {
        this.data.set(d);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(err?.error?.message || 'Falha ao carregar check-out.');
      },
    });
  }

  hasChecked(key: string, option: string) {
    return Array.isArray(this.answers[key]) && this.answers[key].includes(option);
  }

  toggleChecked(key: string, option: string, checked: boolean) {
    const current = Array.isArray(this.answers[key]) ? [...this.answers[key]] : [];
    this.answers[key] = checked ? Array.from(new Set([...current, option])) : current.filter((item) => item !== option);
  }

  submit() {
    const d = this.data();
    if (!d) return;

    for (const q of d.perguntas) {
      const value = this.answers[q.key];
      if (!q.required) continue;
      if (q.type === 'CHECK') {
        if (!Array.isArray(value) || value.length === 0) {
          this.error.set(`Campo obrigatorio: ${q.label}`);
          return;
        }
        continue;
      }
      if (value === undefined || value === null || String(value).trim() === '') {
        this.error.set(`Campo obrigatorio: ${q.label}`);
        return;
      }
    }

    this.error.set(null);
    this.success.set(false);
    this.submitting.set(true);

    const payload = {
      email: d.email,
      preenchidoPor: d.responsavel,
      now: new Date().toISOString(),
      respostasJson: JSON.stringify(this.answers),
    };

    this.api.submitCheckout(this.token, payload).subscribe({
      next: () => {
        this.submitting.set(false);
        this.success.set(true);
        this.data.set({ ...d, jaRespondido: true });
      },
      error: (err) => {
        this.submitting.set(false);
        this.error.set(err?.error?.message || 'Falha ao enviar check-out.');
      },
    });
  }
}
