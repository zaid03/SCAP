import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MonitorContabilizacionComponent } from './monitor-contabilizacion.component';

describe('MonitorContabilizacionComponent', () => {
  let component: MonitorContabilizacionComponent;
  let fixture: ComponentFixture<MonitorContabilizacionComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MonitorContabilizacionComponent]
    })
    .compileComponents();

    fixture = TestBed.createComponent(MonitorContabilizacionComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('selects only the invoices on the current page', () => {
    component.facturas = [{ facnum: 1 }, { facnum: 2 }, { facnum: 3 }];
    component.pageSize = 2;
    component.page = 0;

    component.selectingAll(component.paginatedFacturas);

    expect(component.caughtFacturas).toEqual(component.facturas.slice(0, 2));
  });

  it('does not add the current page invoices more than once', () => {
    component.facturas = [{ facnum: 1 }, { facnum: 2 }, { facnum: 3 }];
    component.pageSize = 2;
    component.page = 0;

    component.selectingAll(component.paginatedFacturas);
    component.selectingAll(component.paginatedFacturas);

    expect(component.caughtFacturas).toEqual(component.facturas.slice(0, 2));
  });

  it('deselects only invoices on the current page', () => {
    component.facturas = [{ facnum: 1 }, { facnum: 2 }, { facnum: 3 }, { facnum: 4 }];
    component.pageSize = 2;
    component.caughtFacturas = component.facturas.slice(0, 4);
    component.page = 0;

    component.deselectingAll(component.paginatedFacturas);

    expect(component.caughtFacturas).toEqual(component.facturas.slice(2));
  });

  it('reports whether every invoice on the current page is selected', () => {
    component.facturas = [{ facnum: 1 }, { facnum: 2 }, { facnum: 3 }];
    component.pageSize = 2;
    component.caughtFacturas = component.facturas.slice(0, 2);

    expect(component.isSelectedAll).toBeTrue();

    component.page = 1;
    expect(component.isSelectedAll).toBeFalse();
  });
});
