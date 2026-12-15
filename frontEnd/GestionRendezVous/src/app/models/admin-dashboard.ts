export interface MedecinDashboardOption {
  id: string;
  nomComplet: string;
  specialite: string | null;
}

export interface DashboardFilters {
  specialites: string[];
  medecins: MedecinDashboardOption[];
}

export interface AdminDashboardStats {
  totalRendezVous: number;
  evolutionPourcentage: number;
  medecinsActifs: number;
  medecinsEnAttente: number;
  patientsInscrits: number;
  tauxAnnulation: number;
  tauxRendezVousTermines: number;
  evolutionLabels: string[];
  evolutionRendezVous: number[];
  rendezVousParStatut: Record<string, number>;
  rendezVousParSpecialite: Record<string, number>;
  topMedecins: Record<string, number>;
}
