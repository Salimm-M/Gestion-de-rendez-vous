import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Subscription, interval } from 'rxjs';
import { NotificationMedecin } from '../models/medecin-rendez-vous';
import { MedecinRendezVousService } from '../services/medecin-rendez-vous-service';

@Component({
  selector: 'app-medecin-layout',
  standalone: true,
  imports: [CommonModule, MatIconModule, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './medecin-layout.html',
  styleUrl: './medecin-layout.css'
})
export class MedecinLayoutComponent implements OnInit, OnDestroy {
  notifications: NotificationMedecin[] = [];
  notificationsNonLues = 0;
  notificationsOuvertes = false;
  notificationsErreur = '';
  private polling?: Subscription;

  constructor(
    private service: MedecinRendezVousService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerNotifications();
    this.chargerCompteur();
    this.polling = interval(30000).subscribe(() => this.chargerCompteur());
  }

  ngOnDestroy(): void {
    this.polling?.unsubscribe();
  }

  basculerNotifications(): void {
    this.notificationsOuvertes = !this.notificationsOuvertes;
    if (this.notificationsOuvertes) this.chargerNotifications();
  }

  lireNotification(notification: NotificationMedecin): void {
    if (notification.lue) return;
    this.service.marquerNotificationLue(notification.id).subscribe({
      next: notificationLue => {
        this.notifications = this.notifications.map(item =>
          item.id === notificationLue.id ? notificationLue : item
        );
        this.notificationsNonLues = Math.max(0, this.notificationsNonLues - 1);
        this.cdr.detectChanges();
      },
      error: () => {
        this.notificationsErreur = 'Impossible de marquer cette notification comme lue.';
        this.cdr.detectChanges();
      }
    });
  }

  formatDate(date: string): string {
    return new Date(date).toLocaleString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  private chargerNotifications(): void {
    this.notificationsErreur = '';
    this.service.getNotifications().subscribe({
      next: notifications => {
        this.notifications = notifications;
        this.cdr.detectChanges();
      },
      error: () => {
        this.notificationsErreur = 'Impossible de charger les notifications.';
        this.cdr.detectChanges();
      }
    });
  }

  private chargerCompteur(): void {
    this.service.getNombreNotificationsNonLues().subscribe({
      next: resultat => {
        this.notificationsNonLues = resultat.nonLues;
        this.cdr.detectChanges();
      },
      error: () => {
        this.notificationsErreur = 'Le compteur de notifications est indisponible.';
        this.cdr.detectChanges();
      }
    });
  }
}
