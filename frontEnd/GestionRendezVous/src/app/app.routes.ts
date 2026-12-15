import { Routes } from '@angular/router';
import { ListUtlisateurs } from './list-utlisateurs/list-utlisateurs';
import { authGuard } from './guards/auth-guard';
import { InscriptionMedecinComponent } from './inscription-medcien/inscription-medcien';
import { PublicLayoutComponent } from './public/public-layout';
import { AccueilPublicComponent } from './public/accueil-public/accueil-public';
import { AdminMedecinsComponent } from './admin-medecins-component/admin-medecins-component';
import { AdminLayoutComponent } from './admin-layout/admin-layout';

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
      { path: '', pathMatch: 'full', redirectTo: 'medecins' },
      { path: 'medecins', component: AdminMedecinsComponent },
      { path: 'users', component: ListUtlisateurs, canActivate: [authGuard] }
    ]
  },
  { path: 'users', pathMatch: 'full', redirectTo: 'admin/users' },
  { path: '**', redirectTo: '' }
];