import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MonitorDe413Component } from './monitor-de-413.component';

describe('MonitorDe413Component', () => {
  let component: MonitorDe413Component;
  let fixture: ComponentFixture<MonitorDe413Component>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MonitorDe413Component]
    })
    .compileComponents();

    fixture = TestBed.createComponent(MonitorDe413Component);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
