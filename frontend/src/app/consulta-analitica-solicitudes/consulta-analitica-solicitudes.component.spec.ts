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

  it('sorts text columns lexically', () => {
    component.solicitudes = [{ artcod: 'A2' }, { artcod: 'A10' }];

    component.toggleSort('artcod');

    expect(component.solicitudes.map(row => row.artcod)).toEqual(['A10', 'A2']);
  });

  it('sorts units and prices numerically', () => {
    component.solicitudes = [
      { mmauni: 10, mmapre: 20 },
      { mmauni: 2, mmapre: 3 }
    ];

    component.toggleSort('mmauni');
    expect(component.solicitudes.map(row => row.mmauni)).toEqual([2, 10]);

    component.toggleSort('mmapre');
    expect(component.solicitudes.map(row => row.mmapre)).toEqual([3, 20]);
  });

  it('sorts warehouse code as text and calculated importe numerically', () => {
    component.solicitudes = [
      { mag: { depcod: 'A2' }, mmauni: 2, mmapre: 10 },
      { mag: { depcod: 'A10' }, mmauni: 3, mmapre: 5 }
    ];

    component.toggleSort('mag.depcod');
    expect(component.solicitudes.map(row => row.mag.depcod)).toEqual(['A10', 'A2']);

    component.toggleSort('calculateImporte');
    expect(component.solicitudes.map(row => row.mmauni * row.mmapre)).toEqual([15, 20]);
  });
});
