import { Component } from '@angular/core';
import { TranslatePipe } from 'i18n';

@Component({
  selector: 'app-moderation-page',
  standalone: true,
  imports: [TranslatePipe],
  template: `
    <div class="adm-card">
      <h2>{{ 'nav.moderation' | t }}</h2>
      <p>Zero flagged tenant support or compliance escalations currently open.</p>
    </div>
  `,
})
export class ModerationPageComponent {}
