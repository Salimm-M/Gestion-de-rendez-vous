import { TestBed } from '@angular/core/testing';

import { AdminMedecinService } from './admin-medecin-service';

describe('AdminMedecinService', () => {
  let service: AdminMedecinService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(AdminMedecinService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
