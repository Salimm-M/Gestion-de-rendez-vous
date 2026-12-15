import { Routes } from '@angular/router';
import { ListUtlisateurs } from './list-utlisateurs/list-utlisateurs';
import { authGuard } from './guards/auth-guard';
import { InscriptionMedecinComponent } from './inscription-medcien/inscription-medcien';
import { PublicLayoutComponent } from './public/public-layout';
import { AccueilPublicComponent } from './public/accueil-public/accueil-public';
import { AdminMedecinsComponent } from './admin-medecins-component/admin-medecins-component';
import { AdminLayoutComponent } from './admin-layout/admin-layout';
import { AdminDashboardComponent } from './admin-dashboard/admin-dashboard';
import { AdminChatbotComponent } from './admin-chatbot/admin-chatbot';
import { MedecinLayoutComponent } from './medecin-layout/medecin-layout';
import { MedecinDashboardComponent } from './medecin-dashboard/medecin-dashboard';
import { MedecinRendezVousComponent } from './medecin-rendez-vous/medecin-rendez-vous';
import { medecinGuard } from './guards/medecin.guard';
import { MedecinDisponibilitesComponent } from './medecin-disponibilites/medecin-disponibilites';

export const routes: Routes = [


  {
    path: '',
    component: PublicLayoutComponent,
    children: [
      { path: '', component: AccueilPublicComponent },
      { path: 'inscription-medecin', component: InscriptionMedecinComponent },
      { path: 'inscrit', component: InscriptionMedecinComponent }
    ]
  },


  {
    path: 'admin',
    component: AdminLayoutComponent,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: AdminDashboardComponent, canActivate: [authGuard] },
      { path: 'assistant', component: AdminChatbotComponent, canActivate: [authGuard] },
      { path: 'medecins', component: AdminMedecinsComponent },
      { path: 'users', component: ListUtlisateurs, canActivate: [authGuard] }
    ]
  },
  {
    path: 'medecin',
    component: MedecinLayoutComponent,
    canActivate: [medecinGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: MedecinDashboardComponent },
      { path: 'rendez-vous', component: MedecinRendezVousComponent },
      { path: 'disponibilites', component: MedecinDisponibilitesComponent }
    ]
  },
  { path: 'users', pathMatch: 'full', redirectTo: 'admin/users' },
  { path: '**', redirectTo: '' }
];