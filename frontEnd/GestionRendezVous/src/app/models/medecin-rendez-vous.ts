export interface MedecinRendezVous {
  id: string;
  dateHeure: string;
  patientNom: string;
  patientPrenom: string;
  motif: string | null;
  statut: 'EN_ATTENTE' | 'CONFIRME' | 'TERMINE' | 'ANNULE';
}

export interface MedecinDashboardStats {
  totalRendezVous: number;
  rendezVousEnAttente: number;
  rendezVousConfirmes: number;
  rendezVousTermines: number;
  rendezVousAnnules: number;
  rendezVousAujourdhui: number;
  patientsSuivis: number;
  evolutionLabels: string[];
  evolutionRendezVous: number[];
  rendezVousParStatut: Record<string, number>;
  statistiquesConsultations: Record<string, number>;
  prochainsRendezVous: MedecinRendezVous[];
  derniersRendezVous: MedecinRendezVous[];
}

export interface MedicamentOrdonnance {
  id?: string;
  nom: string;
  dosage: string;
  frequence: string;
  duree: string;
  consignes: string;
}

export interface Ordonnance {
  id: string;
  dateCreation: string;
  medicaments: MedicamentOrdonnance[];
}

export interface OrdonnanceRequest {
  medicaments: MedicamentOrdonnance[];
}

export interface NotificationMedecin {
  id: string;
  message: string;
  dateCreation: string;
  destinataireId: string;
  type: 'NOUVEAU_RENDEZ_VOUS' | 'RENDEZ_VOUS_CONFIRME';
  lue: boolean;
  rendezVousId: string;
}

export interface NotificationUnreadCount {
  nonLues: number;
}
