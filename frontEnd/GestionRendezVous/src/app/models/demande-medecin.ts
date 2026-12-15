
export interface Medecin {
  nom: string;
  prenom: string;
  email: string;
  telephone: string;
  gouvernorat: string;
  delegation: string;
}

export interface DemandeMedecin {
  id: string;
  numeroOrdre: string;
  specialite: string;
  statut: 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';
  dateSoumission: string;
  utilisateur: Medecin;
}
