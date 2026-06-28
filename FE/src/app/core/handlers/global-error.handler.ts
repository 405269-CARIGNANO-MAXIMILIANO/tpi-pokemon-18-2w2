import { ErrorHandler, inject, Injectable } from '@angular/core';
import { LogService } from '../services/log.service';

@Injectable()
export class GlobalErrorHandler implements ErrorHandler {
  private readonly log = inject(LogService);

  handleError(error: unknown): void {
    const message = error instanceof Error ? error.message : String(error);
    const stack   = error instanceof Error ? error.stack  : undefined;

    this.log.error('GlobalErrorHandler', `Error no controlado: ${message}`, stack);
  }
}
