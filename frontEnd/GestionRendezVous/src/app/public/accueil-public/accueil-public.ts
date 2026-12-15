import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-accueil-public',
  standalone: true,
  imports: [RouterLink, MatButtonModule, MatIconModule],
  templateUrl: './accueil-public.html',
  styleUrl: './accueil-public.css'
})
export class AccueilPublicComponent {

  chiffres = [
    { icone: 'public',        valeur: '24',     label: 'gouvernorats couverts' },
    { icone: 'schedule',      valeur: '24h/24', label: 'réservation en ligne' },
    { icone: 'verified_user', valeur: '100 %',  label: 'médecins vérifiés' },
    { icone: 'mail',          valeur: 'Email',  label: 'confirmation de chaque demande' }
  ];

  avantages = [
    {
      icone: 'search',
      titre: 'Trouvez le bon médecin',
      texte: 'Recherchez par spécialité et par région pour trouver un praticien près de chez vous.'
    },
    {
      icone: 'verified',
      titre: 'Des médecins vérifiés',
      texte: 'Chaque médecin est validé par un administrateur à partir de son numéro d’ordre.'
    },
    {
      icone: 'event_available',
      titre: 'Réservation simple',
      texte: 'Choisissez un créneau disponible et confirmez votre rendez-vous en quelques clics.'
    },
    {
      icone: 'calendar_month',
      titre: 'Un planning maîtrisé',
      texte: 'Les médecins gèrent leurs disponibilités et leurs rendez-vous depuis un espace dédié.'
    }
  ];

  etapes = [
    { numero: 1, titre: 'Cherchez', texte: 'Choisissez une spécialité et votre gouvernorat.' },
    { numero: 2, titre: 'Réservez', texte: 'Sélectionnez le créneau qui vous convient.' },
    { numero: 3, titre: 'Consultez', texte: 'Recevez la confirmation et rendez-vous chez votre médecin.' }
  ];

  specialites = [
    { nom: 'Médecine générale', icone: 'medical_services' },
    { nom: 'Cardiologie',       icone: 'favorite' },
    { nom: 'Pédiatrie',         icone: 'child_care' },
    { nom: 'Gynécologie',       icone: 'pregnant_woman' },
    { nom: 'Ophtalmologie',     icone: 'visibility' },
    { nom: 'ORL',               icone: 'hearing' },
    { nom: 'Neurologie',        icone: 'psychology' },
    { nom: 'Dermatologie',      icone: 'face' }
  ];

  creneaux = ['09:00', '09:30', '10:30', '11:00'];
}
