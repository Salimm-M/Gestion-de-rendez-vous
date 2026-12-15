
export interface Medecin {
  id: number;
  keycloakId: string;
  nom: string;
  prenom: string;
  email: string;
  telephone: string;
  numeroOrdre: string;
  specialite: string;
  actif: boolean;
  adresse: {
    adresseComplete: string;
    gouvernorat: string;
    delegation: string;
  };
}

export interface DemandeMedecin {
  id: number;
  numeroOrdre: string;
  specialite: string;
  statut: 'EN_ATTENTE' | 'APPROUVEE' | 'REFUSEE';
  dateSoumission: string;
  utilisateur: Medecin;
}
