import { ComponentFixture, TestBed } from '@angular/core/testing';

import { TranspasoFacturasComponent } from './transpaso-facturas.component';

describe('TranspasoFacturasComponent', () => {
  let component: TranspasoFacturasComponent;
  let fixture: ComponentFixture<TranspasoFacturasComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TranspasoFacturasComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(TranspasoFacturasComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
