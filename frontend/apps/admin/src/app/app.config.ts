import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { authTokenInterceptor } from '@frontend/platform-auth';
import { errorToastInterceptor, languageInterceptor } from '@frontend/platform-http';
import { appRoutes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(appRoutes),
    provideHttpClient(
      withInterceptors([
        languageInterceptor,
        authTokenInterceptor,
        errorToastInterceptor,
      ])
    ),
  ],
};