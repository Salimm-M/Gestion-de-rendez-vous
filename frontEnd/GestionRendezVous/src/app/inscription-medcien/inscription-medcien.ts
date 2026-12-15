import {
  Component,
  OnInit,
  OnDestroy,
  signal,
  inject,
  ViewChild,
  ElementRef
} from '@angular/core';

import { CommonModule } from '@angular/common';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
  AbstractControl,
  ValidationErrors,
  ValidatorFn
} from '@angular/forms';

import { HttpClient } from '@angular/common/http';
import { Subscription } from 'rxjs';

import * as L from 'leaflet';

import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatStepperModule } from '@angular/material/stepper';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

import { GOUVERNORATS } from '../tunisie.data';

interface Option {
  value: string;
  label: string;
}

// TODO: déplacer dans environment.ts
const API_URL = 'http://192.168.1.151:8091/api/auth/inscription-medecin';

// Icône du marker (évite le bug des icônes cassées avec Angular/Webpack)
const MARKER_ICON = L.icon({
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
  iconSize: [25, 41],
  iconAnchor: [12, 41],
  popupAnchor: [1, -34],
  shadowSize: [41, 41]
});

@Component({
  selector: 'app-inscription-medecin',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatIconModule,
    MatButtonModule,
    MatStepperModule,
    MatSelectModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './inscription-medcien.html',
  styleUrl: './inscription-medcien.css'
})
export class InscriptionMedecinComponent implements OnInit, OnDestroy {

  private fb = inject(FormBuilder);
  private http = inject(HttpClient);

  @ViewChild('mapContainer', { static: false }) mapEl?: ElementRef<HTMLDivElement>;

  gouvernorats = signal<Option[]>([]);
  delegations = signal<Option[]>([]);

  hidePassword = signal(true);
  hideConfirmation = signal(true);

  loading = signal(false);
  submitted = signal(false);
  errorMessage = signal('');

  private subs = new Subscription();

  // Carte Leaflet
  private map?: L.Map;
  private marker?: L.Marker;

  specialites: string[] = [
    'Médecine générale', 'Cardiologie', 'Dermatologie', 'Pédiatrie',
    'Gynécologie', 'Ophtalmologie', 'ORL', 'Neurologie', 'Psychiatrie',
    'Radiologie', 'Chirurgie générale', 'Chirurgie orthopédique', 'Urologie',
    'Pneumologie', 'Gastro-entérologie', 'Endocrinologie', 'Rhumatologie',
    'Néphrologie', 'Anesthésie-réanimation', 'Médecine interne', 'Oncologie',
    'Autre'
  ];

  // Validation confirmation mot de passe
  private passwordMatchValidator: ValidatorFn = (
    control: AbstractControl
  ): ValidationErrors | null => {
    const password = control.parent?.get('motDePasse')?.value;
    const confirmation = control.value;
    if (!confirmation) return null;
    return password === confirmation ? null : { mismatch: true };
  };

  personalForm = this.fb.group({
    nom: ['', Validators.required],
    prenom: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    telephone: ['', [
      Validators.required,
      // Numéro tunisien : 8 chiffres, avec ou sans +216
      Validators.pattern(/^(\+216)?\s?[0-9]{2}\s?[0-9]{3}\s?[0-9]{3}$/)
    ]],
    motDePasse: ['', [Validators.required, Validators.minLength(8)]],
    confirmation: ['', [Validators.required, this.passwordMatchValidator]]
  });

  proForm = this.fb.group({
    numeroOrdre: ['', Validators.required],
    specialite: ['', Validators.required]
  });

  addressForm = this.fb.group({
    adresseComplete: ['', Validators.required],
    gouvernorat: ['', Validators.required],
    delegation: [{ value: '', disabled: true }, Validators.required],
    latitude: [null as number | null, [Validators.min(-90), Validators.max(90)]],
    longitude: [null as number | null, [Validators.min(-180), Validators.max(180)]]
  });

  ngOnInit(): void {

    this.gouvernorats.set(
      Object.keys(GOUVERNORATS).map(g => ({ value: g, label: g }))
    );

    // Changement de gouvernorat -> recharger les délégations
    this.subs.add(
      this.addressForm.controls.gouvernorat.valueChanges.subscribe(value => {

        const delegationCtrl = this.addressForm.controls.delegation;
        const liste = GOUVERNORATS[value as string] || [];

        delegationCtrl.setValue('');
        this.delegations.set(liste.map(d => ({ value: d, label: d })));

        if (liste.length) {
          delegationCtrl.enable();
        } else {
          delegationCtrl.disable();
        }
      })
    );

    // Revalider la confirmation quand le mot de passe change
    this.subs.add(
      this.personalForm.controls.motDePasse.valueChanges.subscribe(() => {
        this.personalForm.controls.confirmation.updateValueAndValidity({
          emitEvent: false
        });
      })
    );

    // Saisie manuelle lat/lng -> déplacer le marker
    const syncFromInputs = () => {
      const lat = this.addressForm.controls.latitude.value;
      const lng = this.addressForm.controls.longitude.value;
      if (
        lat !== null && lng !== null &&
        this.addressForm.controls.latitude.valid &&
        this.addressForm.controls.longitude.valid
      ) {
        this.placeMarker(lat, lng, true);
      }
    };

    this.subs.add(this.addressForm.controls.latitude.valueChanges.subscribe(syncFromInputs));
    this.subs.add(this.addressForm.controls.longitude.valueChanges.subscribe(syncFromInputs));
  }

  // Initialisation Leaflet
  initMap(): void {

    const element = this.mapEl?.nativeElement;
    if (!element) return;

    // Si la carte existe déjà, juste recalculer sa taille
    if (this.map) {
      this.map.invalidateSize();
      return;
    }

    try {
      this.map = L.map(element).setView([33.8869, 9.5375], 6);

      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(this.map);

      // Cliquer sur la carte pour choisir la position
      this.map.on('click', (event: L.LeafletMouseEvent) => {
        this.setPoint(event.latlng.lat, event.latlng.lng, false);
      });

      // Restaurer la position existante
      const latitude = this.addressForm.controls.latitude.value;
      const longitude = this.addressForm.controls.longitude.value;

      if (latitude !== null && longitude !== null) {
        this.placeMarker(latitude, longitude, true);
      }

      // Le conteneur vient d'apparaître (étape du stepper)
      setTimeout(() => this.map?.invalidateSize(), 0);

    } catch (error) {
      console.error('Erreur Leaflet:', error);
      this.errorMessage.set('Impossible de charger la carte.');
    }
  }

  // Ajouter ou déplacer le marker
  private placeMarker(lat: number, lng: number, zoom: boolean): void {

    if (!this.map) return;

    if (!this.marker) {

      this.marker = L.marker([lat, lng], {
        draggable: true,
        icon: MARKER_ICON
      }).addTo(this.map);

      this.marker.on('dragend', () => {
        const p = this.marker?.getLatLng();
        if (p) {
          this.setPoint(p.lat, p.lng, false);
        }
      });

    } else {
      this.marker.setLatLng([lat, lng]);
    }

    if (zoom) {
      this.map.setView([lat, lng], 13);
    } else {
      this.map.panTo([lat, lng]);
    }
  }

  // Enregistrer latitude et longitude
  private setPoint(lat: number, lng: number, zoom: boolean): void {

    // emitEvent false pour éviter la boucle avec syncFromInputs
    this.addressForm.patchValue({
      latitude: Number(lat.toFixed(6)),
      longitude: Number(lng.toFixed(6))
    }, { emitEvent: false });

    this.placeMarker(lat, lng, zoom);
  }

  // Utiliser la position GPS
  useMyPosition(): void {

    if (!navigator.geolocation) {
      this.errorMessage.set('La géolocalisation n’est pas supportée.');
      return;
    }

    navigator.geolocation.getCurrentPosition(
      position => {
        this.setPoint(position.coords.latitude, position.coords.longitude, true);
        this.errorMessage.set('');
      },
      () => {
        this.errorMessage.set('Impossible de récupérer votre position.');
      }
    );
  }

  // Changement d'étape
  onStepChange(index: number): void {
    if (index === 2) {
      // Laisser le temps à l'étape de devenir visible
      setTimeout(() => this.initMap(), 300);
    }
  }

  // Envoyer l'inscription
  submit(): void {

    if (
      this.personalForm.invalid ||
      this.proForm.invalid ||
      this.addressForm.invalid
    ) {
      this.personalForm.markAllAsTouched();
      this.proForm.markAllAsTouched();
      this.addressForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');

    // Ne pas envoyer la confirmation au backend
    const { confirmation, ...personalData } = this.personalForm.getRawValue();

    const data = {
      ...personalData,
      ...this.proForm.getRawValue(),
      ...this.addressForm.getRawValue()
    };

    this.http.post(API_URL, data).subscribe({

      next: () => {
        this.loading.set(false);
        this.submitted.set(true);
        this.destroyMap();
      },

      error: error => {
        this.loading.set(false);
        this.errorMessage.set(
          error.error?.message ||
          'Une erreur est survenue lors de l’inscription.'
        );
        console.error('Erreur inscription:', error);
      }
    });
  }

  // Détruire la carte
  private destroyMap(): void {
    this.marker?.remove();
    this.marker = undefined;

    this.map?.remove();
    this.map = undefined;
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
    this.destroyMap();
  }
}