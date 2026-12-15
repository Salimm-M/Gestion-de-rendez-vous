import {
  Component,
  ElementRef,
  inject,
  OnDestroy,
  OnInit,
  signal,
  ViewChild
} from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators
} from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Subscription } from 'rxjs';
import * as L from 'leaflet';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatStepper, MatStepperModule } from '@angular/material/stepper';
import { GOUVERNORATS } from '../tunisie.data';

const API_URL = 'http://192.168.1.151:8091/api/auth/inscription-medecin';

@Component({
  selector: 'app-admin-ajouter-medecin',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSelectModule,
    MatStepperModule
  ],
  templateUrl: './admin-ajouter-medecin.html',
  styleUrl: './admin-ajouter-medecin.css'
})
export class AdminAjouterMedecinComponent implements OnInit, OnDestroy {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private dialogRef = inject(MatDialogRef<AdminAjouterMedecinComponent>);

  @ViewChild('mapContainer') mapEl?: ElementRef<HTMLDivElement>;

  gouvernorats = Object.keys(GOUVERNORATS);
  delegations = signal<string[]>([]);
  specialites = [
    'Médecine générale', 'Cardiologie', 'Dermatologie', 'Pédiatrie',
    'Gynécologie', 'Ophtalmologie', 'ORL', 'Neurologie', 'Psychiatrie',
    'Radiologie', 'Chirurgie générale', 'Chirurgie orthopédique', 'Urologie',
    'Pneumologie', 'Gastro-entérologie', 'Endocrinologie', 'Rhumatologie',
    'Néphrologie', 'Anesthésie-réanimation', 'Médecine interne', 'Oncologie',
    'Autre'
  ];
  loading = signal(false);
  errorMessage = signal('');
  private subs = new Subscription();
  private map?: L.Map;
  private marker?: L.Marker;

  private markerIcon = L.icon({
    iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
    iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
    shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
    iconSize: [25, 41],
    iconAnchor: [12, 41],
    popupAnchor: [1, -34],
    shadowSize: [41, 41]
  });

  // ✅ El error "mismatch" yetzed 3al group W 3al control confirmation
  private passwordMatchValidator: ValidatorFn = (
    control: AbstractControl
  ): ValidationErrors | null => {
    const password = control.get('motDePasse')?.value;
    const confirmationCtrl = control.get('confirmation');
    const mismatch = !!confirmationCtrl?.value && password !== confirmationCtrl.value;

    if (confirmationCtrl) {
      const { mismatch: _old, ...others } = confirmationCtrl.errors ?? {};
      const errors = mismatch ? { ...others, mismatch: true } : others;
      confirmationCtrl.setErrors(
        Object.keys(errors).length ? errors : null,
        { emitEvent: false }
      );
    }

    return mismatch ? { mismatch: true } : null;
  };

  personalForm = this.fb.group({
    nom: ['', Validators.required],
    prenom: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    telephone: ['', [
      Validators.required,
      Validators.pattern(/^(\+216)?\s?[0-9]{2}\s?[0-9]{3}\s?[0-9]{3}$/)
    ]],
    motDePasse: ['', [Validators.required, Validators.minLength(8)]],
    confirmation: ['', Validators.required]
  }, { validators: this.passwordMatchValidator });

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
  }, {
    validators: control => {
      const latitude = control.get('latitude')?.value;
      const longitude = control.get('longitude')?.value;
      return (latitude === null) === (longitude === null)
        ? null
        : { coordinatesIncomplete: true };
    }
  });

  ngOnInit(): void {
    this.subs.add(this.addressForm.controls.gouvernorat.valueChanges.subscribe(value => {
      const delegations = GOUVERNORATS[value ?? ''] || [];
      this.delegations.set(delegations);
      this.addressForm.controls.delegation.setValue('');

      if (delegations.length) {
        this.addressForm.controls.delegation.enable();
      } else {
        this.addressForm.controls.delegation.disable();
      }
    }));

    const syncFromInputs = () => {
      const latitude = this.addressForm.controls.latitude.value;
      const longitude = this.addressForm.controls.longitude.value;
      if (latitude !== null && longitude !== null) {
        this.placeMarker(latitude, longitude, true);
      }
    };
    this.subs.add(this.addressForm.controls.latitude.valueChanges.subscribe(syncFromInputs));
    this.subs.add(this.addressForm.controls.longitude.valueChanges.subscribe(syncFromInputs));
  }

  continuerEtape(form: FormGroup, stepper: MatStepper): void {
    if (form.invalid) {
      form.markAllAsTouched();

      // 🔍 Debug: chouf fil console chkoun el control invalid
      const invalids = Object.entries(form.controls)
        .filter(([, c]) => c.invalid)
        .map(([name, c]) => ({ name, errors: c.errors }));
      console.warn('Step invalide:', invalids, 'Group errors:', form.errors);
      return;
    }
    stepper.next();
  }

  onStepChange(index: number): void {
    if (index === 2) {
      setTimeout(() => this.initMap(), 300);
    }
  }

  private initMap(): void {
    const element = this.mapEl?.nativeElement;
    if (!element) return;

    if (this.map) {
      this.map.invalidateSize();
      return;
    }

    this.map = L.map(element).setView([33.8869, 9.5375], 6);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
    }).addTo(this.map);
    this.map.on('click', event => this.setPoint(event.latlng.lat, event.latlng.lng, false));

    const latitude = this.addressForm.controls.latitude.value;
    const longitude = this.addressForm.controls.longitude.value;
    if (latitude !== null && longitude !== null) {
      this.placeMarker(latitude, longitude, true);
    }
  }

  private placeMarker(latitude: number, longitude: number, zoom: boolean): void {
    if (!this.map) return;

    if (!this.marker) {
      this.marker = L.marker([latitude, longitude], {
        draggable: true,
        icon: this.markerIcon
      }).addTo(this.map);
      this.marker.on('dragend', () => {
        const point = this.marker?.getLatLng();
        if (point) this.setPoint(point.lat, point.lng, false);
      });
    } else {
      this.marker.setLatLng([latitude, longitude]);
    }

    if (zoom) {
      this.map.setView([latitude, longitude], 13);
    } else {
      this.map.panTo([latitude, longitude]);
    }
  }

  private setPoint(latitude: number, longitude: number, zoom: boolean): void {
    this.addressForm.patchValue({
      latitude: Number(latitude.toFixed(6)),
      longitude: Number(longitude.toFixed(6))
    }, { emitEvent: false });
    this.placeMarker(latitude, longitude, zoom);
  }

  utiliserMaPosition(): void {
    if (!navigator.geolocation) {
      this.errorMessage.set('La géolocalisation n’est pas supportée.');
      return;
    }

    navigator.geolocation.getCurrentPosition(
      position => {
        this.setPoint(position.coords.latitude, position.coords.longitude, true);
        this.errorMessage.set('');
      },
      () => this.errorMessage.set('Impossible de récupérer votre position.')
    );
  }

  fermer(): void {
    this.dialogRef.close();
  }

  ajouter(): void {
    if (this.personalForm.invalid || this.proForm.invalid || this.addressForm.invalid) {
      this.personalForm.markAllAsTouched();
      this.proForm.markAllAsTouched();
      this.addressForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');

    const { confirmation, ...personalData } = this.personalForm.getRawValue();
    const data = {
      ...personalData,
      ...this.proForm.getRawValue(),
      ...this.addressForm.getRawValue()
    };

    this.http.post(API_URL, data).subscribe({
      next: () => this.dialogRef.close(true),
      error: error => {
        this.loading.set(false);
        this.errorMessage.set(
          error.error?.message || 'Une erreur est survenue lors de l’inscription.'
        );
        console.error('Erreur inscription médecin:', error);
      }
    });
  }

  ngOnDestroy(): void {
    this.subs.unsubscribe();
    this.marker?.remove();
    this.map?.remove();
  }
}
