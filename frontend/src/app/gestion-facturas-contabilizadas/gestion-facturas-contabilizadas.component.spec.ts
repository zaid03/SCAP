import { ComponentFixture, TestBed } from '@angular/core/testing';

import { GestionFacturasContabilizadasComponent } from './gestion-facturas-contabilizadas.component';

describe('GestionFacturasContabilizadasComponent', () => {
  let component: GestionFacturasContabilizadasComponent;
  let fixture: ComponentFixture<GestionFacturasContabilizadasComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GestionFacturasContabilizadasComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(GestionFacturasContabilizadasComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
