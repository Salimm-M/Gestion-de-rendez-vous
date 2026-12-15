import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

const API_URL = 'http://192.168.1.151:8091/api/utilisateurs/patients';

@Component({
  selector: 'app-admin-ajouter-patient',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressSpinnerModule
  ],
  templateUrl: './admin-ajouter-patient.html',
  styleUrl: './admin-ajouter-patient.css'
})
export class AdminAjouterPatientComponent {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private dialogRef = inject(MatDialogRef<AdminAjouterPatientComponent>);

  loading = signal(false);
  errorMessage = signal('');

  patientForm = this.fb.group({
    nom: ['', Validators.required],
    prenom: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    telephone: ['', [
      Validators.required,
      Validators.pattern(/^(\+216)?\s?[0-9]{2}\s?[0-9]{3}\s?[0-9]{3}$/)
    ]],
    motDePasse: ['', [Validators.required, Validators.minLength(8)]]
  });

  fermer(): void {
    this.dialogRef.close();
  }

  ajouter(): void {
    if (this.patientForm.invalid) {
      this.patientForm.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');
    const data = this.patientForm.getRawValue();

    this.http.post(API_URL, data, { responseType: 'text' }).subscribe({
      next: () => this.dialogRef.close(true),
      error: error => {
        this.loading.set(false);
        this.errorMessage.set(
          error.error?.message ||
          (typeof error.error === 'string' ? error.error : null) ||
          'Une erreur est survenue lors de la création du patient.'
        );
        console.error('Erreur ajout patient:', error);
      }
    });
  }
}
