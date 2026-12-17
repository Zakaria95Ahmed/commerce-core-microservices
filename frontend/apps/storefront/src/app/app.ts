import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { I18nService } from '@frontend/i18n';
import { ThemeService } from '@frontend/ui';

@Component({
  imports: [RouterOutlet],
  selector: 'storefront-root',
  templateUrl: './app.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  readonly i18n = inject(I18nService);
  readonly theme = inject(ThemeService);
}