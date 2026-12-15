import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ChartData, ChartOptions } from 'chart.js';
import { BaseChartDirective, provideCharts, withDefaultRegisterables } from 'ng2-charts';
import { MatIconModule } from '@angular/material/icon';
import { AdminDashboardStats, DashboardFilters, MedecinDashboardOption } from '../models/admin-dashboard';
import { AdminDashboardService } from '../services/admin-dashboard-service';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, BaseChartDirective, MatIconModule],
  providers: [provideCharts(withDefaultRegisterables())],
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.css'
})
export class AdminDashboardComponent implements OnInit {
  filtres: DashboardFilters = { specialites: [], medecins: [] };
  statistiques: AdminDashboardStats | null = null;
  chargement = false;
  erreur = '';
  periode = '30jours';
  dateDebut = '';
  dateFin = '';
  specialite = '';
  medecinId = '';

  lineChartData: ChartData<'line'> = {
    labels: [],
    datasets: [{ data: [], label: 'Rendez-vous', borderColor: '#3678e5', backgroundColor: '#dce9ff', fill: true, tension: 0.3 }]
  };
  lineChartOptions: ChartOptions<'line'> = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
  };

  doughnutChartData: ChartData<'doughnut'> = { labels: [], datasets: [{ data: [], backgroundColor: ['#3678e5', '#f4b740', '#ed6a72', '#37b897'] }] };
  doughnutChartOptions: ChartOptions<'doughnut'> = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { position: 'bottom' } }
  };

  barChartData: ChartData<'bar'> = {
    labels: [],
    datasets: [{ data: [], label: 'Rendez-vous', backgroundColor: '#3678e5', borderRadius: 6 }]
  };
  barChartOptions: ChartOptions<'bar'> = {
    responsive: true,
    maintainAspectRatio: false,
    indexAxis: 'y',
    plugins: { legend: { display: false } },
    scales: { x: { beginAtZero: true, ticks: { precision: 0 } } }
  };

  constructor(private dashboardService: AdminDashboardService,private cdr: ChangeDetectorRef) {}

  ngOnInit(): void {
    this.choisirPeriode('30jours');
    this.dashboardService.getFiltres().subscribe({
      next: (filtres) => this.filtres = filtres,
      error: () => this.erreur = 'Impossible de charger les filtres du dashboard.'
    });
    this.appliquerFiltres();
    this.cdr.detectChanges();
  }

  get medecinsFiltres(): MedecinDashboardOption[] {
    return this.filtres.medecins.filter(medecin =>
      !this.specialite || medecin.specialite === this.specialite
    );
  }

  choisirPeriode(periode: string): void {
    this.periode = periode;
    if (periode === 'personnalisee') {
      return;
    }

    const aujourdHui = new Date();
    const debut = new Date(aujourdHui);
    if (periode === '7jours') {
      debut.setDate(aujourdHui.getDate() - 6);
    } else if (periode === '30jours') {
      debut.setDate(aujourdHui.getDate() - 29);
    } else if (periode === 'mois') {
      debut.setDate(1);
    }

    this.dateDebut = this.formaterDate(debut);
    this.dateFin = this.formaterDate(aujourdHui);
  }

  changerSpecialite(): void {
    if (!this.medecinsFiltres.some(medecin => medecin.id === this.medecinId)) {
      this.medecinId = '';
    }
  }

  appliquerFiltres(): void {
    if (!this.dateDebut || !this.dateFin || this.dateDebut > this.dateFin) {
      this.erreur = 'Veuillez choisir une plage de dates valide.';
      return;
    }

    this.chargement = true;
    this.erreur = '';
    this.dashboardService.getStatistiques(
      this.dateDebut,
      this.dateFin,
      this.specialite,
      this.medecinId
    ).subscribe({
      next: (statistiques) => {
        this.statistiques = statistiques;
        this.actualiserGraphiques(statistiques);
        this.chargement = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.erreur = 'Impossible de charger les statistiques.';
        this.chargement = false;
      }
    });
  }

  reinitialiserFiltres(): void {
    this.specialite = '';
    this.medecinId = '';
    this.choisirPeriode('30jours');
    this.appliquerFiltres();
  }

  private actualiserGraphiques(statistiques: AdminDashboardStats): void {
    this.lineChartData = {
      labels: statistiques.evolutionLabels,
      datasets: [{
        data: statistiques.evolutionRendezVous,
        label: 'Rendez-vous',
        borderColor: '#3678e5',
        backgroundColor: '#dce9ff',
        fill: true,
        tension: 0.3
      }]
    };

    const statuts = Object.entries(statistiques.rendezVousParStatut);
    this.doughnutChartData = {
      labels: statuts.map(([label]) => label),
      datasets: [{
        data: statuts.map(([, total]) => total),
        backgroundColor: ['#3678e5', '#f4b740', '#ed6a72', '#37b897']
      }]
    };

    const medecins = Object.entries(statistiques.topMedecins);
    this.barChartData = {
      labels: medecins.map(([nom]) => nom),
      datasets: [{
        data: medecins.map(([, total]) => total),
        label: 'Rendez-vous',
        backgroundColor: '#3678e5',
        borderRadius: 6
      }]
    };
  }

  private formaterDate(date: Date): string {
    const mois = String(date.getMonth() + 1).padStart(2, '0');
    const jour = String(date.getDate()).padStart(2, '0');
    return `${date.getFullYear()}-${mois}-${jour}`;
  }
}
