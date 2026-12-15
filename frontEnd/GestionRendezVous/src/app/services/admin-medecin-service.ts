
import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { DemandeMedecin } from '../models/demande-medecin';

@Injectable({
  providedIn: 'root'
})
export class AdminMedecinService {

  private api = 'http://192.168.1.151:8091/api/admin/demandes-medecins';

  constructor(private http: HttpClient) {}

  getDemandes(): Observable<DemandeMedecin[]> {
    return this.http.get<DemandeMedecin[]>(this.api + '/en-attente');
  }

  activer(id: string): Observable<string> {
    return this.http.put(
      `${this.api}/${id}/activer`,
      {},
      { responseType: 'text' }
    );
  }

  refuser(id: string): Observable<string> {
    return this.http.put(
      `${this.api}/${id}/refuser`,
      {},
      { responseType: 'text' }
    );
  }
}
