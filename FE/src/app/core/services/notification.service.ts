import { Injectable } from '@angular/core';
import type { Observable } from 'rxjs';
import { BehaviorSubject } from 'rxjs';
import type { Notification, NotificationType } from '../../shared/models/notification.model';


@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly notifications$ = new BehaviorSubject<Notification[]>([]);

  getNotifications(): Observable<Notification[]> {
    return this.notifications$.asObservable();
  }

  /**
   * @param duration ms before auto-dismiss; {@code 0} keeps it until closed manually.
   */
  show(title: string, message: string, type: NotificationType, duration = 3000): void {
    const notification: Notification = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
      title,
      message,
      type
    };

    const current = this.notifications$.getValue();
    this.notifications$.next([...current, notification]);

    if (duration > 0) {
      setTimeout(() => this.remove(notification.id), duration);
    }
  }

  remove(id: string): void {
    const current = this.notifications$.getValue();
    this.notifications$.next(current.filter(n => n.id !== id));
  }

  clearAll(): void {
    this.notifications$.next([]);
  }


  showKO(pokemonName: string): void {
    this.show('KO!', `${pokemonName} was knocked out`, 'ko', 4000);
  }

  showPrizeTaken(count: number): void {
    this.show(
      'Prize Card',
      `You took ${count} Prize Card${count > 1 ? 's' : ''}`,
      'prize',
      3000
    );
  }

  showMyTurn(): void {
    this.show('Your turn!', '', 'turn', 2000);
  }

  showOpponentTurn(): void {
    this.show("Opponent's turn", 'Wait for your turn', 'info', 2000);
  }

  showStatusApplied(pokemonName: string, status: string): void {
    this.show('Status applied', `${pokemonName} is now ${status}`, 'status', 3000);
  }

  showVictory(): void {
    this.show('You win!', 'Congratulations!', 'victory', 0);
  }

  showDefeat(): void {
    this.show('You lose', 'Better luck next time', 'defeat', 0);
  }

  showDisconnected(): void {
    this.showSingleton('conn', 'Disconnected', 'Reconnecting...', 'warning', 0);
  }

  showReconnected(): void {
    this.removeSingleton('conn');
    this.show('Reconnected', "You're back in the game", 'success', 3000);
  }

  private showSingleton(tag: string, title: string, message: string, type: NotificationType, duration: number): void {
    this.removeSingleton(tag);
    const notification: Notification = {
      id: `singleton-${tag}`,
      title,
      message,
      type
    };
    const current = this.notifications$.getValue();
    this.notifications$.next([...current, notification]);
    if (duration > 0) setTimeout(() => this.remove(notification.id), duration);
  }

  private removeSingleton(tag: string): void {
    const current = this.notifications$.getValue();
    this.notifications$.next(current.filter(n => n.id !== `singleton-${tag}`));
  }
}
