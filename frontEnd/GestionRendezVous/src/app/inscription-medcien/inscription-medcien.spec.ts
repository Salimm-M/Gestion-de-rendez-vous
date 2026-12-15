import { ComponentFixture, TestBed } from '@angular/core/testing';

import { InscriptionMedcien } from './inscription-medcien';

describe('InscriptionMedcien', () => {
  let component: InscriptionMedcien;
  let fixture: ComponentFixture<InscriptionMedcien>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [InscriptionMedcien],
    }).compileComponents();

    fixture = TestBed.createComponent(InscriptionMedcien);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
