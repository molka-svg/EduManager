import { Injectable, signal } from '@angular/core';

export type TypeNotification = 'succes' | 'erreur' | 'info';

export interface Notification {
  id: number;
  type: TypeNotification;
  message: string;
}

/** Petits messages de confirmation ou d'erreur affichés en bas de l'écran. */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private compteur = 0;
  readonly notifications = signal<Notification[]>([]);

  succes(message: string): void { this.afficher('succes', message); }
  erreur(message: string): void { this.afficher('erreur', message); }
  info(message: string): void { this.afficher('info', message); }

  fermer(id: number): void {
    this.notifications.update((liste) => liste.filter((n) => n.id !== id));
  }

  private afficher(type: TypeNotification, message: string): void {
    const id = ++this.compteur;
    this.notifications.update((liste) => [...liste, { id, type, message }]);
    setTimeout(() => this.fermer(id), 4500);
  }
}
