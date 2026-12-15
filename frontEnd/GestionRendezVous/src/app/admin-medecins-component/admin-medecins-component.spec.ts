import { ComponentFixture, TestBed } from '@angular/core/testing';

import { AdminMedecinsComponent } from './admin-medecins-component';

describe('AdminMedecinsComponent', () => {
  let component: AdminMedecinsComponent;
  let fixture: ComponentFixture<AdminMedecinsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminMedecinsComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminMedecinsComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
