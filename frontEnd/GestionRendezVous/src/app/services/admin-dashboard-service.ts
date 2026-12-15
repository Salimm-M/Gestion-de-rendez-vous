import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AdminDashboardStats,
  DashboardFilters
} from '../models/admin-dashboard';

@Injectable({
  providedIn: 'root'
})
export class AdminDashboardService {
  private api = 'http://192.168.1.151:8091/api/admin/dashboard';

  constructor(private http: HttpClient) {}

  getFiltres(): Observable<DashboardFilters> {
    return this.http.get<DashboardFilters>(`${this.api}/filters`);
  }

  getStatistiques(
    startDate: string,
    endDate: string,
    specialite: string,
    medecinId: string
  ): Observable<AdminDashboardStats> {
    let params = new HttpParams()
      .set('startDate', startDate)
      .set('endDate', endDate);

    if (specialite) {
      params = params.set('specialite', specialite);
    }
    if (medecinId) {
      params = params.set('medecinId', medecinId);
    }

    return this.http.get<AdminDashboardStats>(`${this.api}/stats`, { params });
  }
}
