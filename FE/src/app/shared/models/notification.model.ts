export type NotificationType =
  | 'ko'
  | 'prize'
  | 'turn'
  | 'status'
  | 'victory'
  | 'defeat'
  | 'warning'
  | 'success'
  | 'info';

export interface Notification {
  id: string;
  title: string;
  message: string;
  type: NotificationType;
}
