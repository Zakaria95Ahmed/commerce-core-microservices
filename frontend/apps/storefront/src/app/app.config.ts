import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';
import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';
import { provideRouter } from '@angular/router';
import { authTokenInterceptor } from '@frontend/platform-auth';
import { errorToastInterceptor, languageInterceptor } from '@frontend/platform-http';
import { appRoutes } from './app.routes';
import { SeoService } from './services/seo.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideClientHydration(withEventReplay()),
    provideBrowserGlobalErrorListeners(),
    provideRouter(appRoutes),
    provideAppInitializer(() => {
      inject(SeoService).initRouteTracking();
    }),
    provideHttpClient(
      withFetch(),
      withInterceptors([languageInterceptor, authTokenInterceptor, errorToastInterceptor])
    ),
  ],
};