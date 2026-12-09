import { Component, HostListener} from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { CommonModule, JsonPipe } from '@angular/common';
import { DatePipe } from '@angular/common';
import { SidebarComponent } from '../sidebar/sidebar.component';
import { CurrencyPipe } from '@angular/common';

import jsPDF from 'jspdf';
import autoTable from 'jspdf-autotable';
import { environment } from '../../environments/environment';
import * as XLSX from 'xlsx';
import { saveAs } from 'file-saver';

@Component({
  selector: 'app-monitor-de-413',
  standalone: true,
  imports: [CommonModule, FormsModule, SidebarComponent],
  providers: [DatePipe, CurrencyPipe],
  templateUrl: './monitor-de-413.component.html',
  styleUrls: ['./monitor-de-413.component.css']
})
export class MonitorDe413Component {
  //3 dots menu 
  showMenu = false;
  toggleMenu(event: MouseEvent): void {
    event.stopPropagation();
    this.showMenu = !this.showMenu;
  }

  @HostListener('document:click')
  closeMenu(): void {
    this.showMenu = false;
  }

  constructor(private http: HttpClient, private router: Router, private datePipe: DatePipe, private currencyPipe: CurrencyPipe ) {}

  //global variables
  private entcod: number | null = null;
  eje: number | null = null;
  centroGestor: string = '';
  backupCge: string = '';
  facturas: any[] = [];
  page = 0;
  pageSize = 20;
  mainFacturaSuccess: string = '';
  mainFacturaError: string = '';
  isLoading: boolean = false;

  ngOnInit(): void{
    this.limpiarMEssages();
    const entidad = sessionStorage.getItem('Entidad');
    const eje = sessionStorage.getItem('EJERCICIO');
    const cge = sessionStorage.getItem('CENTROGESTOR');

    if (cge){ const parsed = JSON.parse(cge); this.centroGestor = parsed.value; this.backupCge = this.centroGestor}
    if (entidad) {const parsed = JSON.parse(entidad); this.entcod = parsed.ENTCOD;}
    if (eje) {const parsed = JSON.parse(eje); this.eje = parsed.eje;}

    if (!entidad || this.entcod === null || !eje || this.eje === null) {
      sessionStorage.clear();
      alert('Debes iniciar sesión para acceder a esta página.');
      this.router.navigate(['/login']);
      return;
    }

    this.fetchFacturas();
  }

  fetchFacturas() {

  }

  main_search: string = '';
  fechaTipo: 'registro' | 'factura' | '' = '';
  fromDate: string = '';
  toDate: string = ';'
  searchFactura() {

  }

  limpiarSearch() {
    this.limpiarMEssages();
    this.main_search = '';
    this.centroGestor = this.backupCge;
  }

  //misc 
  limpiarMEssages() {
    this.mainFacturaSuccess = '';
    this.mainFacturaError = '';
  }
}