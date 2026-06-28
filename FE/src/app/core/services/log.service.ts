import { Injectable } from '@angular/core';
import { environment } from '../../../environments/environment';

export type LogLevel = 'debug' | 'info' | 'warn' | 'error';

const LEVEL_RANK: Record<LogLevel, number> = {
  debug: 0,
  info:  1,
  warn:  2,
  error: 3,
};

const MIN_LEVEL: LogLevel = environment.production ? 'warn' : 'debug';

const STYLES: Record<LogLevel, string> = {
  debug: 'color: #9ca3af; font-weight: normal',
  info:  'color: #38bdf8; font-weight: bold',
  warn:  'color: #f59e0b; font-weight: bold',
  error: 'color: #ef4444; font-weight: bold',
};

@Injectable({ providedIn: 'root' })
export class LogService {

  debug(context: string, message: string, ...args: unknown[]): void {
    this.print('debug', context, message, ...args);
  }

  info(context: string, message: string, ...args: unknown[]): void {
    this.print('info', context, message, ...args);
  }

  warn(context: string, message: string, ...args: unknown[]): void {
    this.print('warn', context, message, ...args);
  }

  error(context: string, message: string, ...args: unknown[]): void {
    this.print('error', context, message, ...args);
  }

  private print(level: LogLevel, context: string, message: string, ...args: unknown[]): void {
    if (LEVEL_RANK[level] < LEVEL_RANK[MIN_LEVEL]) return;

    const timestamp = new Date().toLocaleTimeString('es-AR', { hour12: false });
    const label = `[${level.toUpperCase().padEnd(5)}] [${timestamp}] [${context}]`;

    const consoleFn = level === 'error' ? console.error
                    : level === 'warn'  ? console.warn
                    : console.log;

    consoleFn(`%c${label}`, STYLES[level], message, ...args);
  }
}
