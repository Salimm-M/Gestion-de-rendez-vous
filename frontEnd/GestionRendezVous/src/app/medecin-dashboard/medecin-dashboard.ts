import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { ChartData, ChartOptions } from 'chart.js';
import { BaseChartDirective, provideCharts, withDefaultRegisterables } from 'ng2-charts';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { MedecinDashboardStats } from '../models/medecin-rendez-vous';
import { MedecinRendezVousService } from '../services/medecin-rendez-vous-service';

@Component({
  selector: 'app-medecin-dashboard',
  standalone: true,
  imports: [CommonModule, BaseChartDirective, MatIconModule, RouterLink],
  providers: [provideCharts(withDefaultRegisterables())],
  templateUrl: './medecin-dashboard.html',
  styleUrl: './medecin-dashboard.css'
})
export class MedecinDashboardComponent implements OnInit {
  stats: MedecinDashboardStats | null = null;
  chargement = true;
  erreur = '';

  lineData: ChartData<'line'> = { labels: [], datasets: [{ data: [], label: 'Rendez-vous', borderColor: '#3678e5', backgroundColor: '#dce9ff', fill: true, tension: 0.3 }] };
  lineOptions: ChartOptions<'line'> = { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } };
  doughnutData: ChartData<'doughnut'> = { labels: [], datasets: [{ data: [], backgroundColor: ['#3678e5', '#f4b740', '#ed6a72', '#37b897'] }] };
  doughnutOptions: ChartOptions<'doughnut'> = { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } };

  constructor(
    private service: MedecinRendezVousService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {
    this.chargement = true;
    this.erreur = '';
    this.service.getStatistiques().subscribe({
      next: stats => {
        this.stats = stats;
        this.lineData = {
          labels: stats.evolutionLabels,
          datasets: [{ data: stats.evolutionRendezVous, label: 'Rendez-vous', borderColor: '#3678e5', backgroundColor: '#dce9ff', fill: true, tension: 0.3 }]
        };
        const statuts = Object.entries(stats.rendezVousParStatut);
        this.doughnutData = {
          labels: statuts.map(([label]) => label),
          datasets: [{ data: statuts.map(([, valeur]) => valeur), backgroundColor: ['#3678e5', '#f4b740', '#ed6a72', '#37b897'] }]
        };
        this.chargement = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de charger les statistiques du médecin.';
        this.chargement = false;
        this.cdr.detectChanges();
      }
    });
  }

  formatDate(value: string): string {
    return new Date(value).toLocaleString('fr-FR', {
      day: '2-digit', month: '2-digit', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  statutLabel(statut: string): string {
    if (statut === 'CONFIRME') return 'Confirmé';
    if (statut === 'ANNULE') return 'Annulé';
    if (statut === 'TERMINE') return 'Terminé';
    return 'En attente';
  }
}
