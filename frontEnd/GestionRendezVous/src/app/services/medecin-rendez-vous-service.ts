import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  MedecinDashboardStats,
  MedecinRendezVous,
  NotificationMedecin,
  NotificationUnreadCount,
  Ordonnance,
  OrdonnanceRequest
} from '../models/medecin-rendez-vous';

export interface DisponibiliteMedecin {
  jour: string;
  heureDebut: string;
  heureFin: string;
  actif: boolean;
}

@Injectable({ providedIn: 'root' })
export class MedecinRendezVousService {
  private api = 'http://192.168.1.151:8091/api/medecin';

  constructor(private http: HttpClient) {}

  getNotifications(): Observable<NotificationMedecin[]> {
    return this.http.get<NotificationMedecin[]>(`${this.api}/notifications`);
  }

  getNombreNotificationsNonLues(): Observable<NotificationUnreadCount> {
    return this.http.get<NotificationUnreadCount>(`${this.api}/notifications/non-lues/count`);
  }

  marquerNotificationLue(id: string): Observable<NotificationMedecin> {
    return this.http.patch<NotificationMedecin>(
      `${this.api}/notifications/${id}/lire`, {});
  }

  getMesRendezVous(): Observable<MedecinRendezVous[]> {
    return this.http.get<MedecinRendezVous[]>(`${this.api}/rendez-vous/mes-rendez-vous`);
  }

  getDemandesEnAttente(): Observable<MedecinRendezVous[]> {
    return this.http.get<MedecinRendezVous[]>(`${this.api}/rendez-vous/en-attente`);
  }

  getStatistiques(): Observable<MedecinDashboardStats> {
    return this.http.get<MedecinDashboardStats>(`${this.api}/statistiques`);
  }

  confirmer(id: string): Observable<MedecinRendezVous> {
    return this.http.patch<MedecinRendezVous>(
      `${this.api}/rendez-vous/${id}/confirmer`, {});
  }

  refuser(id: string): Observable<MedecinRendezVous> {
    return this.http.patch<MedecinRendezVous>(
      `${this.api}/rendez-vous/${id}/refuser`, {});
  }

  terminer(id: string): Observable<MedecinRendezVous> {
    return this.http.patch<MedecinRendezVous>(
      `${this.api}/rendez-vous/${id}/terminer`, {});
  }

  getDisponibilites(): Observable<DisponibiliteMedecin[]> {
    return this.http.get<DisponibiliteMedecin[]>(`${this.api}/disponibilites`);
  }

  enregistrerDisponibilites(
    disponibilites: DisponibiliteMedecin[]
  ): Observable<DisponibiliteMedecin[]> {
    return this.http.put<DisponibiliteMedecin[]>(
      `${this.api}/disponibilites`,
      disponibilites
    );
  }

  getOrdonnance(rendezVousId: string): Observable<Ordonnance | null> {
    return this.http.get<Ordonnance | null>(
      `${this.api}/rendez-vous/${rendezVousId}/ordonnance`
    );
  }

  enregistrerOrdonnance(
    rendezVousId: string,
    ordonnance: OrdonnanceRequest
  ): Observable<Ordonnance> {
    return this.http.put<Ordonnance>(
      `${this.api}/rendez-vous/${rendezVousId}/ordonnance`,
      ordonnance
    );
  }
}
