import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ListUtlisateurs } from './list-utlisateurs';

describe('ListUtlisateurs', () => {
  let component: ListUtlisateurs;
  let fixture: ComponentFixture<ListUtlisateurs>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ListUtlisateurs]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ListUtlisateurs);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
