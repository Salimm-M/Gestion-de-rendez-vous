import { TestBed } from '@angular/core/testing';

import { Keyloack } from './keyloack';

describe('Keyloack', () => {
  let service: Keyloack;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(Keyloack);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
