import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ConsultaAnaliticaSolicitudesComponent } from './consulta-analitica-solicitudes.component';

describe('ConsultaAnaliticaSolicitudesComponent', () => {
  let component: ConsultaAnaliticaSolicitudesComponent;
  let fixture: ComponentFixture<ConsultaAnaliticaSolicitudesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ConsultaAnaliticaSolicitudesComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ConsultaAnaliticaSolicitudesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
