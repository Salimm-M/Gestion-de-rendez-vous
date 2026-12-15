import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Locality {
  Name: string;
  NameAr: string;
  Value: string; // clé el délégation (nafs Value = nafs délégation)
  PostalCode: string;
  Latitude: number;
  Longitude: number;
}

export interface Governorate {
  Name: string;
  NameAr: string;
  Value: string;
  Delegations: Locality[]; // en fait : liste des localités
}

@Injectable({ providedIn: 'root' })
export class MunicipalityService {
  private http = inject(HttpClient);

  // fichier local (l'API ma tab3athch CORS)
  getMunicipalities(): Observable<Governorate[]> {
    return this.http.get<Governorate[]>('/municipalities.json');
  }
}